package com.lagradost.cloudstream3.ui.result

/**
 * Phone navigation destination (`navigation_results_phone` in `mobile_navigation.xml`).
 * Delegates all Compose UI and ViewModel wiring to [ResultFragmentPhone].
 */
class ResultTrailerPlayer : ResultFragmentPhone() {
    companion object {
        const val TAG = "ResultTrailerPlayer"
    }
}
