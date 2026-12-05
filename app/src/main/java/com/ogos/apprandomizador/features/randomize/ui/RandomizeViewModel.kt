package com.ogos.apprandomizador.features.randomize.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.data.IRouletteSettings
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.ListConfiguration
import com.ogos.apprandomizador.core.model.ListVisibility
import kotlinx.coroutines.flow.map
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.features.randomize.domain.SpinTarget
import com.ogos.apprandomizador.features.randomize.domain.planSpin
import java.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RandomizeViewModel(
    private val repository: IRepository,
    private val entropySource: EntropySource,
    private val rouletteSettings: IRouletteSettings,
) : ViewModel() {

    private var spinRequestId = 0L
    private var spinConfiguration: ListConfiguration? = null
    private val openedListIds = mutableSetOf<Long>()

    /** Coleta reativa da lista atual - cancelada ao trocar de lista. */
    private var currentItemJob: Job? = null

    private val _currentItemList = MutableStateFlow(ItemList(createdAt = Instant.EPOCH))
    val currentItemList: StateFlow<ItemList> = _currentItemList.asStateFlow()
    private val _writeFailed = MutableStateFlow(false)
    val writeFailed = _writeFailed.asStateFlow()
    fun dismissWriteFailure() { _writeFailed.value = false }

    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()
    private val _isInteracting = MutableStateFlow(false)
    val isInteracting: StateFlow<Boolean> = _isInteracting.asStateFlow()
    private val _spinTarget = MutableStateFlow<SpinTarget?>(null)
    val spinTarget: StateFlow<SpinTarget?> = _spinTarget.asStateFlow()

    /**
     * Inverted roll flow: choose the winner up-front using the cryptographic
     * entropy stream, then hand the target to the View; finishSpin() records it.
     */
    fun performRoll() {
        val list = currentItemList.value
        val pool = list.drawPool
        if (pool.isEmpty() || _isSpinning.value || _isInteracting.value) return

        val nextRequestId = spinRequestId + 1
        val target = planSpin(
            items = pool,
            listId = list.id,
            seed = entropySource.nextSeed(),
            requestId = nextRequestId,
            fallback = entropySource::fallbackNextInt
        )

        spinConfiguration = ListConfiguration.from(list)
        spinRequestId = nextRequestId
        _spinTarget.value = target
        _isSpinning.value = true
    }

    /**
     * Wheel-completion callback. Records the draw atomically via the repository's
     * recordDraw (draw_history entry + ItemList counters in one transaction).
     * The item/listId validation guards against list changes during the spin, and
     * the null-target check guards against double completion
     * (e.g. animation finished + cancellation race).
     */
    fun finishSpin() {
        val target = _spinTarget.value ?: return
        // Clear the target synchronously to guard against double completion.
        _spinTarget.value = null
        val configuration = spinConfiguration
        spinConfiguration = null
        if (configuration != null && configuration.listId == target.listId) {
            // Persist-before-publish: the draw is recorded FIRST; the result is
            // only surfaced (and the button re-enabled) after the Room write
            // commits, so a process death between landing and commit can never
            // show an unpersisted result.
            viewModelScope.launch {
                try {
                    repository.recordDraw(configuration, target.targetItem)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    _writeFailed.value = true
                } finally {
                    _isSpinning.value = false
                }
            }
        } else {
            _isSpinning.value = false
        }
    }

    fun setInteracting(interacting: Boolean) {
        _isInteracting.value = interacting
    }

    fun toggleCenterItem(itemIndex: Int) {
        if (_isSpinning.value || _isInteracting.value) return
        val list = _currentItemList.value
        val item = list.items.getOrNull(itemIndex) ?: return
        if (item.enabled && !list.canDisable(itemIndex)) return
        viewModelScope.launch {
            repository.setItemEnabled(list.id, itemIndex, enabled = !item.enabled)
        }
    }

    fun resetDisabledItems() {
        if (_isSpinning.value || _isInteracting.value) return
        val listId = _currentItemList.value.id
        viewModelScope.launch {
            repository.setAllEnabled(listId, enabled = true)
        }
    }

    fun setCurrentItem(id: Long) {
        spinConfiguration = null
        _spinTarget.value = null
        _isSpinning.value = false
        _isInteracting.value = false
        currentItemJob?.cancel()
        currentItemJob = viewModelScope.launch {
            if (openedListIds.add(id) && rouletteSettings.resetOnEnterEnabled()) {
                repository.setAllEnabled(id, true)
            }
            repository.getItemFlow(id).collect { item ->
                if (item != null) {
                    _currentItemList.value = item
                }
            }
        }
    }

    private val listsByMode = ListVisibility.entries.associateWith { mode ->
        repository.allItems.map { lists -> lists.filter(mode::isVisible) }
    }

    fun getAllItems(mode: ListVisibility = ListVisibility.DRAW): Flow<List<ItemList>> = listsByMode.getValue(mode)

    fun finishShuffle(configuration: ListConfiguration, seed: ByteArray, resultIds: List<String>) {
        val executionId = "${configuration.listId}:" + java.security.MessageDigest.getInstance("SHA-256")
            .digest(seed).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        viewModelScope.launch {
            try {
                repository.recordShuffle(configuration, executionId, resultIds)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _writeFailed.value = true
            }
        }
    }

    /** Semente efêmera para embaralhamento visual, sem alterar o sorteio ou gravar dados. */
    fun nextShuffleSeed(): ByteArray = entropySource.nextSeed()
}
