package com.junebug.emulator.app.tv.input

import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.lifecycle.lifecycleScope
import com.junebug.emulator.R
import com.junebug.emulator.app.shared.input.InputBindingUpdater
import com.junebug.emulator.app.shared.input.InputDeviceManager
import com.junebug.emulator.app.tv.shared.BaseTVActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

class TVGamePadBindingActivity : BaseTVActivity() {
    @Inject
    lateinit var inputDeviceManager: InputDeviceManager

    private lateinit var inputBindingUpdater: InputBindingUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inputBindingUpdater = InputBindingUpdater(inputDeviceManager, intent)

        if (null == savedInstanceState) {
            val fragment =
                TVGamePadBindingFragment.create(
                    inputBindingUpdater.getTitle(applicationContext),
                    inputBindingUpdater.getMessage(applicationContext),
                )
            GuidedStepSupportFragment.addAsRoot(this, fragment, android.R.id.content)
        }
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        return inputBindingUpdater.handleKeyEvent(event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        val result = inputBindingUpdater.handleKeyEvent(event)

        if (result && event.action == KeyEvent.ACTION_UP) {
            lifecycleScope.launch {
                try {
                    inputBindingUpdater.updateBinding(event)
                    finish()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "Failed to update controller binding")
                    Toast.makeText(
                        this@TVGamePadBindingActivity,
                        R.string.gamepad_binding_update_failed,
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }

        return result
    }
}
