package com.loggym

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.loggym.domain.logic.NativeMuscleGroupNames
import com.loggym.ui.components.labelRes

/** Os mesmos rótulos que o app entrega, para testar a colisão de nomes com os nativos. */
val nativeGroupNames = NativeMuscleGroupNames { ApplicationProvider.getApplicationContext<Context>().getString(it.labelRes()) }
