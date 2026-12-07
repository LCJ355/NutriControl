package com.nutricontrol.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Colores de estado que se adaptan al tema.
 *
 * En oscuro se usan fondos muy apagados (casi negros con un matiz de color)
 * para no encender media pantalla con tarjetas pastel, y textos claros. En
 * claro se mantienen los tonos originales.
 */
@Composable
fun esTemaOscuro(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun colorExito(): Color = if (esTemaOscuro()) GreenSuccessDark else GreenSuccess

@Composable
fun fondoExito(): Color =
    if (esTemaOscuro()) Color(0xFF17351C) else GreenSuccessLight

@Composable
fun colorAviso(): Color = if (esTemaOscuro()) OrangeWarningDark else OrangeWarning

@Composable
fun fondoAviso(): Color =
    if (esTemaOscuro()) Color(0xFF3A2A10) else OrangeWarningLight

@Composable
fun colorError(): Color = if (esTemaOscuro()) RedErrorDark else RedError

@Composable
fun fondoError(): Color =
    if (esTemaOscuro()) Color(0xFF3B1A1C) else RedErrorLight
