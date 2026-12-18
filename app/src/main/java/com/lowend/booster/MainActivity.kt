package com.lowend.booster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.enableEdgeToEdge
import com.lowend.booster.ui.BoosterTheme
import com.lowend.booster.ui.BoosterViewModel
import com.lowend.booster.ui.MainScreen

class MainActivity : ComponentActivity() {
    private val vm: BoosterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoosterTheme {
                MainScreen(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }
}
