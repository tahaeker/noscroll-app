package com.noscroll.app.service.core

/**
 * Kısa video engelleme yaşam döngüsünü yöneten saf-Kotlin Durum Makinesi (Finite State Machine).
 *
 * Çözdüğü sorunlar:
 * 1. Normal gönderi akışında (NORMAL_CONTENT) yüksek frekanslı scroll/content olaylarını
 *    debounce ederek CPU/pil tüketimini ve kaydırma takılmalarını azaltır.
 * 2. 4-tık yarış durumunda 1000ms körlük yerine kısa yeniden doğrulama (350ms) ile
 *    animasyonda yutulan geri tuşunu hızla telafi eder.
 * 3. Oturum tekilleştirme (15 sn penceresi) ile aynı girişte birden fazla çıkış hamlesi
 *    yapılsa bile metriği yalnızca +1 oturum olarak sayar.
 */
class BlockingStateMachine(
    private val scrollDebounceMs: Long = DEFAULT_SCROLL_DEBOUNCE_MS,
    private val exitRetryWindowMs: Long = DEFAULT_EXIT_RETRY_WINDOW_MS,
    private val sessionDedupWindowMs: Long = DEFAULT_SESSION_DEDUP_WINDOW_MS,
) {

    enum class ScreenState {
        IDLE,
        NORMAL_CONTENT,
        SHORT_DETECTED,
        EXITING,
    }

    enum class EventPriority {
        PRIORITY_NAVIGATION,
        CONTENT_UPDATE,
        SCROLL,
    }

    data class ActionOutcome(
        val shouldIncrementMetric: Boolean,
        val newState: ScreenState,
    )

    companion object {
        const val DEFAULT_SCROLL_DEBOUNCE_MS = 300L
        const val DEFAULT_EXIT_RETRY_WINDOW_MS = 350L
        const val DEFAULT_SESSION_DEDUP_WINDOW_MS = 15_000L
    }

    var currentState: ScreenState = ScreenState.IDLE
        private set

    var currentPackage: String = ""
        private set

    private var lastEvaluationMs: Long = Long.MIN_VALUE
    private var lastActionMs: Long = Long.MIN_VALUE
    private val lastCountedSessionByPlatform = HashMap<String, Long>()

    @Synchronized
    fun shouldEvaluate(
        packageName: String,
        priority: EventPriority,
        nowMs: Long,
    ): Boolean {
        if (packageName.isEmpty()) return false

        // Yeni uygulamaya geçildiyse state sıfırlanır ve anında değerlendirilir
        if (packageName != currentPackage) {
            currentPackage = packageName
            currentState = ScreenState.IDLE
            lastEvaluationMs = Long.MIN_VALUE
            return true
        }

        return when (currentState) {
            ScreenState.EXITING -> {
                val elapsed = nowMs - lastActionMs
                elapsed >= exitRetryWindowMs
            }
            ScreenState.NORMAL_CONTENT -> {
                when (priority) {
                    EventPriority.PRIORITY_NAVIGATION -> true
                    EventPriority.CONTENT_UPDATE,
                    EventPriority.SCROLL -> {
                        lastEvaluationMs == Long.MIN_VALUE || (nowMs - lastEvaluationMs) >= scrollDebounceMs
                    }
                }
            }
            ScreenState.IDLE,
            ScreenState.SHORT_DETECTED -> true
        }
    }

    @Synchronized
    fun onEvaluationResult(
        packageName: String,
        platformId: String,
        shortDetected: Boolean,
        actionExecuted: Boolean,
        nowMs: Long,
    ): ActionOutcome {
        currentPackage = packageName
        lastEvaluationMs = nowMs

        if (!shortDetected) {
            currentState = ScreenState.NORMAL_CONTENT
            return ActionOutcome(
                shouldIncrementMetric = false,
                newState = currentState,
            )
        }

        if (actionExecuted) {
            currentState = ScreenState.EXITING
            lastActionMs = nowMs

            val lastSessionTs = lastCountedSessionByPlatform[platformId]
            val isNewSession = lastSessionTs == null || (nowMs - lastSessionTs) >= sessionDedupWindowMs
            if (isNewSession) {
                lastCountedSessionByPlatform[platformId] = nowMs
            }

            return ActionOutcome(
                shouldIncrementMetric = isNewSession,
                newState = currentState,
            )
        }

        currentState = ScreenState.SHORT_DETECTED
        return ActionOutcome(
            shouldIncrementMetric = false,
            newState = currentState,
        )
    }

    @Synchronized
    fun resetScreenState() {
        currentState = ScreenState.IDLE
        currentPackage = ""
        lastEvaluationMs = Long.MIN_VALUE
    }
}
