package com.br.avoidingpropertydilling.labs.drillinglab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.br.avoidingpropertydilling.ui.theme.AvoidingPropertyDillingTheme
import com.br.avoidingpropertydilling.labs.drillinglab.core.navigation.DrillingLabNavigation

/** Porta de entrada dos labs. Só existe no build de debug, com ícone próprio no launcher. */
class DrillingLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AvoidingPropertyDillingTheme { DrillingLabNavigation() }
        }
    }
}
