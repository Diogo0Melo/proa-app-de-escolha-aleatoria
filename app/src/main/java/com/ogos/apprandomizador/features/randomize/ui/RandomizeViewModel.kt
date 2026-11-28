package com.ogos.apprandomizador.features.randomize.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.data.IRouletteSettings
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.features.randomize.domain.SpinTarget
import com.ogos.apprandomizador.features.randomize.domain.planSpin
import kotlinx.coroutines.Job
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
    private val openedListIds = mutableSetOf<Long>()

    /** Coleta reativa da lista atual - cancelada ao trocar de lista. */
    private var currentItemJob: Job? = null

    private val _currentItemList = MutableStateFlow(ItemList())
    val currentItemList: StateFlow<ItemList> = _currentItemList.asStateFlow()
    private val _currentRandomItem = MutableStateFlow<RaffleItem>(RaffleItem("", 0))
    val currentRandomItem: StateFlow<RaffleItem> = _currentRandomItem.asStateFlow()
    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()
    private val _isInteracting = MutableStateFlow(false)
    val isInteracting: StateFlow<Boolean> = _isInteracting.asStateFlow()
    private val _spinTarget = MutableStateFlow<SpinTarget?>(null)
    val spinTarget: StateFlow<SpinTarget?> = _spinTarget.asStateFlow()

    /**
     * Inverted roll flow: choose the winner up-front, then hand the target to
     * the View. No animation and no recording happens here; finishSpin() does
     * that once the wheel lands.
     *
     * Entropy cocktail: SecureRandom(32B) + nanoTime + relógio de parede + id
     * da thread -> SHA-256. O digest vira um fluxo de blocos que paga, nesta
     * ordem: o índice do vencedor (amostragem por rejeição, uniforme), as
     * cinco unidades da encenação e a semente do embaralhamento da sequência de
     * exibição. Tudo do mesmo acaso — nada de kotlin.random fraco no caminho do
     * sorteio.
     */
    fun performRoll() {
        val list = currentItemList.value
        val pool = list.enabledItems
        if (pool.isEmpty() || _isSpinning.value || _isInteracting.value) return

        val nextRequestId = spinRequestId + 1
        val target = planSpin(
            items = pool,
            listId = list.id,
            seed = entropySource.nextSeed(),
            requestId = nextRequestId,
            fallback = entropySource::fallbackNextInt
        )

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
        // Clear the target synchronously: guards against double completion and
        // lets the View lock the landed sequence immediately.
        _spinTarget.value = null
        val list = currentItemList.value
        // Validate the item is still enabled in the current list (guards against list change during spin)
        if (target.targetItem in list.enabledItems && list.id == target.listId) {
            // Persist-before-publish: the draw is recorded FIRST; the result is
            // only surfaced (and the button re-enabled) after the Room write
            // commits, so a process death between landing and commit can never
            // show an unpersisted result.
            viewModelScope.launch {
                repository.recordDraw(listId = target.listId, itemName = target.targetItem.name)
                // Re-check after the await: if the list switched mid-write, discard
                // the publish (silent-discard semantics), but always re-enable.
                if (currentItemList.value.id == target.listId) {
                    _currentRandomItem.value = target.targetItem
                }
                _isSpinning.value = false
            }
        } else {
            _isSpinning.value = false
        }
    }

    fun defaultText(defaultString: String, color: Long) {
        _currentRandomItem.value = RaffleItem(defaultString, color)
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
        _spinTarget.value = null
        _isSpinning.value = false
        _isInteracting.value = false
        if (_currentItemList.value.id != id) {
            _currentRandomItem.value = RaffleItem("", 0)
        }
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

    fun getAllItems(): Flow<List<ItemList>> = repository.allItems
}
