@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package br.proedit.ios

import android.app.Activity
import android.content.*
import android.net.Uri
import java.io.*
import java.lang.*
import java.lang.Runnable
import kotlinx.cinterop.*
import platform.AVFAudio.*
import platform.CoreGraphics.*
import platform.Foundation.*
import platform.Photos.*
import platform.PhotosUI.*
import platform.UIKit.*
import platform.UniformTypeIdentifiers.*
import platform.darwin.NSObject

object Pastas { private val casa by lazy { NSHomeDirectory() }; val dados: File by lazy { File("$casa/Library/Application Support/proedit").also { it.mkdirs() } }; val tmp: File by lazy { File("$casa/Library/Caches/proedit").also { it.mkdirs() } }; val meios: File by lazy { File(dados, "trazidos").also { it.mkdirs() } }; val prontos: File by lazy { File(dados, "prontos").also { it.mkdirs() } }; val baixados: File by lazy { File("$casa/Documents").also { it.mkdirs() } }
    /** a pasta do app muda de lugar quando ele é atualizado: endereço antigo aponta para o novo */
    fun acerta(p: String): String { val m = Regex("^(?:/private)?(/var/mobile|/Users/[^/]+/Library/Developer/CoreSimulator/Devices/[^/]+/data)/Containers/Data/Application/[^/]+").find(p) ?: return p; return casa + p.substring(m.range.last + 1) }
    fun nomeDe(f: File): String = if (f.parentFile?.path == meios.path) f.name.substringAfter('_', f.name) else f.name
    /** vídeo trazido que projeto nenhum usa mais sai do iPhone depois de um dia */
    fun faxina() { try { val usos = StringBuilder(); fun junta(d: File) { for (f in d.listFiles() ?: return) if (f.isDirectory) { if (f.name != "trazidos" && f.name != "prontos" && f.name != "recortes" && f.name != "meios") junta(f) } else if (f.length() < 20_000_000) usos.append(f.readBytes().decodeToString()) }; junta(dados); val hoje = System.currentTimeMillis(); for (f in meios.listFiles() ?: emptyArray()) if (hoje - f.lastModified() > 24L * 3600_000 && !usos.contains(f.name) && !usos.contains(Uri.encode(f.name))) f.delete(); val ps = (prontos.listFiles() ?: emptyArray()).sortedByDescending { it.lastModified() }; for (f in ps.drop(6)) if (hoje - f.lastModified() > 24L * 3600_000) f.delete() } catch (_: Throwable) {} } }
object Permissoes { private fun mic(p: String) = p.endsWith("RECORD_AUDIO")
            fun tem(p: String): Int = if (mic(p)) (if (AVAudioSession.sharedInstance().recordPermission == AVAudioSessionRecordPermissionGranted) 0 else -1) else 0
    fun pede(p: Array<String>, f: (IntArray) -> Unit) { if (p.none { mic(it) }) { Tela.raiz.post { f(IntArray(p.size)) }; return }; AVAudioSession.sharedInstance().requestRecordPermission { ok -> platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) { f(IntArray(p.size) { if (ok) 0 else -1 }) } } } }
object Galeria { var ultimoErro: String? = null; fun guarda(f: File) { ultimoErro = null; val s = platform.darwin.dispatch_semaphore_create(0); var ok = false; PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { st -> if (st == PHAuthorizationStatusAuthorized || st == PHAuthorizationStatusLimited) PHPhotoLibrary.sharedPhotoLibrary().performChanges({ PHAssetChangeRequest.creationRequestForAssetFromVideoAtFileURL(NSURL.fileURLWithPath(f.path)) }) { r, e -> ok = r; if (!r) ultimoErro = e?.localizedDescription ?: "erro"; platform.darwin.dispatch_semaphore_signal(s) } else { ultimoErro = "sem permissão"; platform.darwin.dispatch_semaphore_signal(s) } }
        platform.darwin.dispatch_semaphore_wait(s, platform.darwin.dispatch_time(platform.darwin.DISPATCH_TIME_NOW, 180_000_000_000L)); if (!ok) Tela.recado(if (ultimoErro == "sem permissão") "O iPhone não deixou guardar em Fotos. Usa o botão Compartilhar ou libera em Ajustes > Pro Edit > Fotos." else "O vídeo está pronto, mas não entrou em Fotos. Usa o botão Compartilhar.", 5000) } }
/** o que abre fora do app: Fotos, Arquivos e a folha de compartilhar */
object Fora { var dono: UIViewController? = null; var tela: Activity? = null; private var segura: Any? = null; private fun mostra(v: UIViewController) { var d = dono ?: return; while (d.presentedViewController != null) d = d.presentedViewController!!; v.popoverPresentationController?.sourceView = d.view; d.presentViewController(v, true, null) }
    private fun responde(c: Int, us: List<Uri>) { segura = null; val i = Intent(null as String?); if (us.isNotEmpty()) { i.data = us[0]; if (us.size > 1) i.clipData = ClipData(us) }; tela?.chega(c, if (us.isEmpty()) Activity.RESULT_CANCELED else Activity.RESULT_OK, i) }
    var ensaio: ((Intent, Int) -> List<Uri>?)? = null
    fun abre(i: Intent, c: Int) { ensaio?.let { f -> f(i, c)?.let { us -> Tela.raiz.post { responde(c, us) }; return } }
        when (i.action) { "chooser" -> abre(i.dentro!!, c)
            Intent.ACTION_SEND -> { val u = i.extras[Intent.EXTRA_STREAM] as? Uri ?: i.clipData?.us?.firstOrNull(); val o: Any = u?.url ?: (i.extras[Intent.EXTRA_TEXT] as? String ?: return); mostra(UIActivityViewController(listOf(o), null)) }
            Intent.ACTION_VIEW, Intent.ACTION_MAIN -> { val u = NSURL.URLWithString("photos-redirect://")!!; UIApplication.sharedApplication.openURL(u, emptyMap<Any?, Any>()) { ok -> if (!ok) Tela.recado("Abre o app Fotos: o vídeo está lá.", 3000) } }
            Intent.ACTION_OPEN_DOCUMENT -> escolhe(i, c); else -> throw RuntimeException("sem app para isso") } }
    private fun escolhe(i: Intent, c: Int) { @Suppress("UNCHECKED_CAST") val ts = (i.extras[Intent.EXTRA_MIME_TYPES] as? Array<String>)?.toList() ?: listOf(i.type ?: "*/*"); val v = ts.any { it.startsWith("video") }; val f = ts.any { it.startsWith("image") }; val varios = i.extras[Intent.EXTRA_ALLOW_MULTIPLE] == true; if (!v && !f) { arquivos(ts, varios, c); return }
        val s = UIAlertController.alertControllerWithTitle(null, null, UIAlertControllerStyleActionSheet); s.addAction(UIAlertAction.actionWithTitle("Fotos do iPhone", UIAlertActionStyleDefault) { _ -> fotos(v, f, varios, c) }); s.addAction(UIAlertAction.actionWithTitle("Arquivos e iCloud Drive", UIAlertActionStyleDefault) { _ -> arquivos(ts, varios, c) }); s.addAction(UIAlertAction.actionWithTitle("Cancelar", UIAlertActionStyleCancel) { _ -> responde(c, emptyList()) }); mostra(s) }
    private var espera: android.app.AlertDialog? = null; private var txt: android.widget.TextView? = null; private fun trazendo(s: String?) { if (s == null) { espera?.dismiss(); espera = null; txt = null; return }; txt?.let { it.text = s; return }; val c = Context.Um; val d = android.util.DisplayMetrics.density; val l = android.widget.LinearLayout(c); l.gravity = 16; l.setPadding((22 * d).toInt(), (6 * d).toInt(), (22 * d).toInt(), (18 * d).toInt()); l.addView(android.widget.ProgressBar(c), (34 * d).toInt(), (34 * d).toInt()); val t = android.widget.TextView(c); t.text = s; t.textSize = 15f; t.setTextColor(0xFFF2F0EC.toInt()); t.setPadding((16 * d).toInt(), 0, 0, 0); l.addView(t, 0, -2); (t.layoutParams as android.widget.LinearLayout.LayoutParams).weight = 1f; txt = t; espera = android.app.AlertDialog.Builder(c).setView(l).setCancelable(false).show() }
    private fun nome(s: String): File { var f: File; do { f = File(Pastas.meios, "${System.currentTimeMillis()}${(0..99).random()}_" + s.replace(Regex("[/:?#%\\n\\t]"), "_").takeLast(80)) } while (f.exists()); return f }; private fun uri(f: File) = Uri.parse("content://meios/" + Uri.encode(f.name))
    private class Fotos(val f: (List<PHPickerResult>) -> Unit) : NSObject(), PHPickerViewControllerDelegateProtocol { override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) { picker.dismissViewControllerAnimated(true, null); @Suppress("UNCHECKED_CAST") f(didFinishPicking as List<PHPickerResult>) } }
    private fun fotos(v: Boolean, f: Boolean, varios: Boolean, c: Int) { val k = PHPickerConfiguration(); k.selectionLimit = if (varios) 0 else 1; k.filter = if (v && f) PHPickerFilter.anyFilterMatchingSubfilters(listOf(PHPickerFilter.videosFilter, PHPickerFilter.imagesFilter)) else if (v) PHPickerFilter.videosFilter else PHPickerFilter.imagesFilter; k.preferredAssetRepresentationMode = PHPickerConfigurationAssetRepresentationModeCurrent; if (varios) k.selection = PHPickerConfigurationSelectionOrdered; val p = PHPickerViewController(k); val d = Fotos { rs -> traz(rs, c) }; segura = d; p.delegate = d; p.presentationController?.delegate = Fechou.also { it.f = { responde(c, emptyList()) } }; mostra(p) }
    private class Fecha : NSObject(), UIAdaptivePresentationControllerDelegateProtocol { var f: (() -> Unit)? = null; override fun presentationControllerDidDismiss(presentationController: UIPresentationController) { f?.invoke(); f = null } }
    private val Fechou by lazy { Fecha() }
    private fun traz(rs: List<PHPickerResult>, c: Int) { Fechou.f = null; if (rs.isEmpty()) { responde(c, emptyList()); return }; val o = arrayOfNulls<Uri>(rs.size); var falta = rs.size; var falhou = 0; trazendo(if (rs.size == 1) "Trazendo de Fotos…" else "Trazendo 1 de ${rs.size}…"); for ((n, r) in rs.withIndex()) { val p = r.itemProvider; val t = listOf(UTTypeMovie, UTTypeImage).map { it.identifier }.firstOrNull { p.hasItemConformingToTypeIdentifier(it) } ?: UTTypeItem.identifier; p.loadFileRepresentationForTypeIdentifier(t) { u, e -> val f = u?.path?.let { File(it) }; if (f != null) { val d = nome(p.suggestedName?.let { it + "." + f.extension } ?: f.name); if (NSFileManager.defaultManager.moveItemAtPath(f.path, d.path, null) || NSFileManager.defaultManager.copyItemAtPath(f.path, d.path, null)) o[n] = uri(d) }
                platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) { falta--; if (o[n] == null) falhou++; if (falta > 0) trazendo("Trazendo ${rs.size - falta + 1} de ${rs.size}…") else { trazendo(null); if (falhou > 0) Tela.recado(if (falhou == 1) "Um arquivo não veio. Se está no iCloud, precisa de internet." else "$falhou arquivos não vieram. Se estão no iCloud, precisam de internet.", 4000); responde(c, o.filterNotNull()) } } } } }
    private class Arqs(val f: (List<NSURL>) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol { @Suppress("UNCHECKED_CAST") override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) = f(didPickDocumentsAtURLs as List<NSURL>)
            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = f(emptyList()) }
    private fun arquivos(ts: List<String>, varios: Boolean, c: Int) { val us = ts.flatMap { when { it.startsWith("video") -> listOf(UTTypeMovie); it.startsWith("image") -> listOf(UTTypeImage); it.startsWith("audio") -> listOf(UTTypeAudio, UTTypeMovie); else -> listOf(UTTypeItem) } }.distinct(); val p = UIDocumentPickerViewController(forOpeningContentTypes = us, asCopy = true); p.allowsMultipleSelection = varios; val d = Arqs { l -> val o = l.mapNotNull { u -> val f = File(u.path!!); val z = nome(f.name); if (NSFileManager.defaultManager.moveItemAtPath(f.path, z.path, null) || NSFileManager.defaultManager.copyItemAtPath(f.path, z.path, null)) uri(z) else null }; responde(c, o) }; segura = d; p.delegate = d; mostra(p) } }

/** começo do app */
class Dono : UIViewController(null, null) { override fun loadView() { view = Tela.base }; override fun prefersStatusBarHidden() = false
            override fun preferredStatusBarStyle() = UIStatusBarStyleLightContent
            
    override fun viewDidLoad() { super.viewDidLoad(); val g = UIScreenEdgePanGestureRecognizer(this, NSSelectorFromString("volta:")); g.edges = UIRectEdgeLeft; view.addGestureRecognizer(g) }
    @ObjCAction fun volta(g: UIScreenEdgePanGestureRecognizer) { if (g.state == UIGestureRecognizerStateEnded && g.translationInView(view).useContents { x } > 60) Inicio.voltar() }
    override fun viewDidAppear(animated: Boolean) { super.viewDidAppear(animated); Inicio.vai() } }
object Inicio { private var foi = false; var criar: (() -> Activity)? = null; var app: (() -> android.app.Application)? = null; var depois: ((Activity) -> Unit)? = null
    fun vai() { if (foi) return; foi = true; Tela.mede(); Audio.toca(); java.util.Locale.setDefault(java.util.Locale("pt", "BR")); app?.invoke()?.onCreate(); val a = criar!!(); Fora.tela = a; a.nasce(); Thread({ Pastas.faxina() }, "faxina").also { it.priority = 1 }.start(); depois?.invoke(a) }
    fun voltar() { val d = android.app.AlertDialog.abertas.lastOrNull(); if (d != null) { d.volta(); return }; if (Tela.teclado > 0) { Tela.escondeTeclado(); return }; Fora.tela?.onBackPressed() }
    fun some() { Fora.tela?.some(); Portao.fecha() }; fun volta() { Portao.abre(); Audio.voltou(); Fora.tela?.volta(); Tela.pede() } }
class AppDelegate @OverrideInit constructor() : UIResponder(), UIApplicationDelegateProtocol { companion object : UIResponderMeta(), UIApplicationDelegateProtocolMeta; private var janela: UIWindow? = null; override fun window() = janela
            override fun setWindow(window: UIWindow?) { janela = window }
    override fun application(application: UIApplication, didFinishLaunchingWithOptions: Map<Any?, *>?): Boolean { val w = UIWindow(UIScreen.mainScreen.bounds); val d = Dono(); Fora.dono = d; w.rootViewController = d; w.overrideUserInterfaceStyle = UIUserInterfaceStyle.UIUserInterfaceStyleDark; janela = w; w.makeKeyAndVisible(); val c = NSNotificationCenter.defaultCenter; c.addObserverForName(UIKeyboardWillChangeFrameNotification, null, NSOperationQueue.mainQueue) { n -> val r = n?.userInfo?.get(UIKeyboardFrameEndUserInfoKey) as? NSValue; val y = r?.CGRectValue()?.useContents { origin.y } ?: 0.0; val h = Tela.base.bounds.useContents { size.height }; Tela.teclado = kotlin.math.max(0.0, h - y); Tela.mede() }
        c.addObserverForName(AVAudioSessionInterruptionNotification, null, NSOperationQueue.mainQueue) { n -> if ((n?.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.intValue == 0) Audio.voltou() }; return true }
    override fun applicationWillResignActive(application: UIApplication) {}
    override fun applicationDidEnterBackground(application: UIApplication) { Inicio.some() }
    override fun applicationWillEnterForeground(application: UIApplication) { Inicio.volta() } }
