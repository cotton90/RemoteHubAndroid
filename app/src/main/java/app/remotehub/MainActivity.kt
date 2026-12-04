package app.remotehub

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.remotehub.logic.AppLock
import app.remotehub.logic.Hub
import app.remotehub.ui.HubApp

/** 앱이 시작되는 곳: 동작(Hub)과 화면(HubApp)을 이어 준다. */
class MainActivity : FragmentActivity() {
    private val hub: Hub by viewModels()
    private var leftAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppLock.attach(this)
        setContent {
            val state by hub.state.collectAsStateWithLifecycle()
            HubApp(state = state, actions = hub)
        }
    }

    // 화면이 보이는 동안에만 PC 상태를 받는다.
    override fun onStart() {
        super.onStart()
        if (leftAt > 0) AppLock.relockIfAway(hub, System.currentTimeMillis() - leftAt)
        hub.setVisible(true)
    }

    override fun onStop() {
        super.onStop()
        leftAt = System.currentTimeMillis()
        hub.setVisible(false)
    }
}
