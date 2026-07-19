package cz.skeleton.notepad

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import cz.skeleton.notepad.security.PrivateSession
import cz.skeleton.notepad.ui.AppNav
import cz.skeleton.notepad.ui.theme.NotepadTheme

// FragmentActivity kvůli androidx BiometricPrompt.
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotepadTheme {
                AppNav()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Odchod do pozadí soukromou sekci vždy zamkne.
        PrivateSession.clear()
    }
}
