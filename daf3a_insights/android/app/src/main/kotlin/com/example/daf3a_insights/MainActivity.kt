package com.example.daf3a_insights

import android.content.Intent
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    companion object {
        private const val CHANNEL = "com.daf3a.insights/intent"
        private const val EXTRA_PAYLOAD = "INSIGHTS_PAYLOAD"
    }

    private var methodChannel: MethodChannel? = null
    private var latestPayload: String? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        latestPayload = intent?.getStringExtra(EXTRA_PAYLOAD)

        methodChannel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).apply {
            setMethodCallHandler { call, result ->
                when (call.method) {
                    "getInitialPayload" -> result.success(latestPayload)
                    else -> result.notImplemented()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val payload = intent.getStringExtra(EXTRA_PAYLOAD)
        if (!payload.isNullOrBlank()) {
            latestPayload = payload
            methodChannel?.invokeMethod("onNewPayload", payload)
        }
    }
}
