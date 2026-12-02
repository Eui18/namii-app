package com.namii.app.core.network

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface ConnectivityMonitor {
    val isOnline: Flow<Boolean>
}

class ObserveConnectivityUseCase @Inject constructor(
    private val monitor: ConnectivityMonitor
) {
    operator fun invoke(): Flow<Boolean> = monitor.isOnline
}