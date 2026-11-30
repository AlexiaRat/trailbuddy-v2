package ro.pub.cs.systems.eim.trailbuddy.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.commit
import ro.pub.cs.systems.eim.trailbuddy.R

class SettingsActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = FragmentContainerView(this).apply { id = R.id.settings_container }
        setContentView(container)

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                replace(R.id.settings_container, SettingsFragment(), SettingsFragment.TAG)
            }
        }
    }

    fun openDiagnostics() {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            setCustomAnimations(
                android.R.anim.slide_in_left,
                android.R.anim.fade_out,
                android.R.anim.fade_in,
                android.R.anim.slide_out_right,
            )
            replace(R.id.settings_container, DiagnosticsFragment(), DiagnosticsFragment.TAG)
            addToBackStack(DiagnosticsFragment.TAG)
        }
    }

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, SettingsActivity::class.java)
    }
}
