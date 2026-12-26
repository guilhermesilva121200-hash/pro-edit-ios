package br.proedit

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import proedit.core.*
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Arquivo de projeto (.proedit) para levar a edição a outro celular. Por dentro é um zip comum: projeto.txt, lista.txt, os arquivos usados (no completo) e os recortes de pessoa já prontos. */
object Pacote {
    class Falta(val i: Int, val nome: String, val tam: Long)
    class Trazido(val texto: String, val nomes: List<String>, val fontes: MutableList<String>, val faltam: List<Falta>)
    private fun olha(c: Context, f: String): Pair<String, Long> { val u = Uri.parse(f); if (f.startsWith("file:")) { val a = File(u.path ?: ""); return a.name to a.length() }; return try { c.contentResolver.query(u, null, null, null, null)?.use { q -> if (!q.moveToFirst()) null else { val n = q.getColumnIndex(OpenableColumns.DISPLAY_NAME); val t = q.getColumnIndex(OpenableColumns.SIZE); (if (n >= 0) q.getString(n) else null) to (if (t >= 0) q.getLong(t) else 0L) } }?.let { (it.first ?: "arquivo") to it.second } ?: ("arquivo" to 0L) } catch (_: Throwable) { "arquivo" to 0L } }
    fun limpo(nome: String) = nome.map { if (it.isLetterOrDigit() || it in " _-") it else '-' }.joinToString("").trim().ifEmpty { "Projeto" }.take(60)
    /** quanto pesa o pacote completo */
    fun peso(c: Context, texto: String) = Mala.fontes(texto).sumOf { olha(c, it).second }
    private fun entra(i: InputStream, o: java.io.OutputStream, avisa: (Long) -> Unit) { val b = ByteArray(1 shl 17); var t = 0L; while (true) { if (Tarefa.parar) throw Parado(); val n = i.read(b); if (n < 0) break; o.write(b, 0, n); t += n; avisa(t) } }

    /** grava em Downloads/Pro Edit e devolve o endereço, pronto para mandar */
    fun salva(c: Context, texto: String, nome: String, completo: Boolean): Uri { val fs = Mala.fontes(texto); val info = fs.map { olha(c, it) }; fun leva(i: Int) = completo || fs[i].startsWith("file:")
            val total = info.indices.sumOf { if (leva(it)) info[it].second else 0L }.coerceAtLeast(1);   // fotos e gravações só existem dentro do app: vão sempre
         val arq = "${limpo(nome)}.proedit"; val r = c.contentResolver; val v = ContentValues(); v.put("_display_name", arq); v.put("mime_type", "application/octet-stream"); var velho: File? = null
        val u: Uri = if (Novo.sdk >= 29) { v.put("relative_path", "Download/Pro Edit"); v.put("is_pending", 1); r.insert(Uri.parse("content://media/external/downloads"), v) } else { @Suppress("DEPRECATION") val d = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Pro Edit").apply { mkdirs() }; val a = File(d, arq); velho = a; v.put("_data", a.path); r.insert(MediaStore.Files.getContentUri("external"), v) } ?: throw IOException("O celular não deixou criar o arquivo em Downloads.")
        try { val saida = velho?.outputStream() ?: r.openOutputStream(u) ?: throw IOException("O celular não deixou criar o arquivo em Downloads."); ZipOutputStream(saida.buffered(1 shl 17)).use { z -> z.setLevel(6); z.putNextEntry(ZipEntry("projeto.txt")); z.write(Mala.guarda(texto, fs).toByteArray()); z.closeEntry()
                val veio = BooleanArray(fs.size); z.setLevel(0); var foi = 0L; for ((i, f) in fs.withIndex()) { if (!leva(i)) continue; val a = try { if (f.startsWith("file:")) File(Uri.parse(f).path!!).inputStream() else r.openInputStream(Uri.parse(f)) } catch (_: Exception) { null } ?: throw IOException("Não encontrei \"${info[i].first}\", que o projeto usa. Ele foi apagado ou movido?"); z.putNextEntry(ZipEntry("arquivos/$i")); a.use { entra(it, z) { t -> Tarefa.avisa(((foi + t) * 98 / total).toInt().coerceIn(0, 98), "Guardando ${i + 1} de ${fs.size}: ${info[i].first}") } }; z.closeEntry(); foi += info[i].second; veio[i] = true }
                Recorte.liga(c); for ((i, f) in fs.withIndex()) Recorte.arquivoDe(f)?.let { a -> z.putNextEntry(ZipEntry("recortes/$i")); a.inputStream().use { entra(it, z) {} }; z.closeEntry() }
                z.setLevel(6); z.putNextEntry(ZipEntry("lista.txt")); z.write(info.mapIndexed { i, (n, t) -> "$i\t${if (veio[i]) 1 else 0}\t$t\t${n.replace('\t', ' ').replace('\n', ' ')}" }.joinToString("\n").toByteArray()); z.closeEntry() }
            if (velho == null) { v.clear(); v.put("is_pending", 0); r.update(u, v, null, null) } } catch (e: Throwable) { try { r.delete(u, null, null) } catch (_: Throwable) {}; velho?.delete(); if (e is Parado) throw e; if (e is IOException && e.message?.contains("ENOSPC") == true) throw IOException("Faltou espaço no celular para guardar o projeto."); throw e }
        return u }

    /** abre um .proedit que veio de fora. Só entram os nomes que o próprio app cria */
    fun traz(c: Context, u: Uri): Trazido { val total = olha(c, u.toString()).second; val novos = HashMap<Int, File>(); val recs = HashMap<Int, File>(); var texto: String? = null; var lista = ""; var ok = false; var lido = 0L; Recorte.liga(c)
        try { val bruto = c.contentResolver.openInputStream(u) ?: throw IOException("Não abri esse arquivo."); val conta = object : FilterInputStream(bruto) { override fun read(b: ByteArray, o: Int, n: Int): Int { val k = super.read(b, o, n); if (k > 0) lido += k; return k } }
            ZipInputStream(conta.buffered(1 shl 17)).use { z -> while (true) { val e = z.nextEntry ?: break; val n = e.name; fun diz(s: String) = Tarefa.avisa(if (total > 0) (lido * 98 / total).toInt().coerceIn(0, 98) else -1, s)
                when { n == "projeto.txt" -> texto = z.readBytes().toString(Charsets.UTF_8); n == "lista.txt" -> lista = z.readBytes().toString(Charsets.UTF_8)
                    n.startsWith("arquivos/") -> { val i = n.drop(9).toIntOrNull() ?: continue; val d = File(Traz.pasta(c), "pe_${System.currentTimeMillis()}_$i.bin"); novos[i] = d; if (total > 0 && d.parentFile!!.usableSpace in 1 until total - lido) throw IOException("Falta espaço no celular para trazer esse projeto."); d.outputStream().buffered(1 shl 17).use { o -> entra(z, o) { diz("Trazendo os vídeos…") } } }
                    n.startsWith("recortes/") -> { val i = n.drop(9).toIntOrNull() ?: continue; val d = File(c.cacheDir, "rec_$i.tmp"); recs[i] = d; d.outputStream().buffered().use { o -> entra(z, o) { diz("Trazendo os recortes…") } } } } } }
            val t = texto ?: throw IOException("Esse não é um arquivo de projeto do Pro Edit (.proedit)."); val ls = lista.lines().mapNotNull { l -> l.split('\t', limit = 4).takeIf { it.size == 4 && it[0].toIntOrNull() != null } }.sortedBy { it[0].toInt() }; val n = ls.size
            // cada arquivo volta com a terminação certa, para a galeria e os leitores reconhecerem
            val nomes = ls.map { it[3] }; val fontes = MutableList(n) { i -> novos[i]?.let { d -> val fim = nomes[i].substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }.take(5); val z = if (fim.isEmpty()) d else File(d.path.removeSuffix("bin") + fim).also { x -> if (d.renameTo(x)) novos[i] = x }; Uri.fromFile(novos[i]!!).toString() } ?: "" }
            for ((i, d) in recs) if (i < n && fontes[i].isNotEmpty()) Recorte.recebe(fontes[i], d); if (n == 0 && "@pe/" in t) throw IOException("Esse arquivo de projeto chegou incompleto. Peça para mandar de novo."); ok = true
            return Trazido(t, nomes, fontes, (0 until n).filter { fontes[it].isEmpty() }.map { Falta(it, nomes[it], ls[it][2].toLongOrNull() ?: 0L) })
        } catch (e: java.util.zip.ZipException) { throw IOException("Esse arquivo de projeto está com defeito ou não é do Pro Edit.") } catch (e: java.io.EOFException) { throw IOException("Esse arquivo de projeto chegou incompleto. Peça para mandar de novo.") } finally { if (!ok) novos.values.forEach { it.delete() }; recs.values.forEach { it.delete() } } }
    /** no projeto leve, casa cada arquivo que falta com os que a pessoa apontou: primeiro pelo nome, depois pelo tamanho */
    fun casa(c: Context, t: Trazido, us: List<Uri>) { val q = us.map { it to olha(c, it.toString()) }.toMutableList(); fun limpo(s: String) = s.substringBeforeLast('.').lowercase()
        for (passo in 0..3) for (f in t.faltam) { if (t.fontes[f.i].isNotEmpty()) continue; val k = q.indexOfFirst { (_, x) -> when (passo) { 0 -> x.first.equals(f.nome, true) && (f.tam == 0L || x.second == f.tam); 1 -> f.tam > 0 && x.second == f.tam; 2 -> limpo(x.first) == limpo(f.nome); else -> t.faltam.count { t.fontes[it.i].isEmpty() } == 1 && q.size == 1 } }; if (k >= 0) { t.fontes[f.i] = q[k].first.toString(); q.removeAt(k) } } }
}
