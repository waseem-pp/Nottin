package com.nottin.app.data

import kotlinx.coroutines.flow.MutableSharedFlow

/** Passes Razorpay results from MainActivity to the Compose payment screen. */
object PaymentBus {
    sealed interface Result {
        data class Success(val orderId: String, val paymentId: String, val signature: String) : Result
        data class Failed(val code: Int, val message: String) : Result
    }
    val results = MutableSharedFlow<Result>(extraBufferCapacity = 1)
}
