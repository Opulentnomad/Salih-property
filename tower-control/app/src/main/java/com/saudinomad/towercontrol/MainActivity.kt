package com.saudinomad.towercontrol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.saudinomad.towercontrol.data.DataStoreSaveStore
import com.saudinomad.towercontrol.ui.TowerApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = DataStoreSaveStore.get(applicationContext)
        setContent { TowerApp(store) }
    }
}
