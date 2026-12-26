@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
package br.proedit.ios
import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass
import platform.UIKit.UIApplicationMain
fun main(a: Array<String>) { Robo.arma(); Inicio.app = { br.proedit.App() }; Inicio.criar = { br.proedit.Main() }; memScoped { autoreleasepool { UIApplicationMain(0, null, null, NSStringFromClass(AppDelegate)) } } }
