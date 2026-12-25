package com.steurendo.bordo.presentation.ui.onboarding

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@Composable
fun OnboardingPage(
    onClickDone: () -> Unit,
    vm: OnboardingViewModel
) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 5 })

    OnboardingTemplate(
        pagerState = pagerState,
        onClickNext = {
            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        },
        onFinish = {
            vm.setOnboardingCompleted()
            onClickDone()
        }
    )
}