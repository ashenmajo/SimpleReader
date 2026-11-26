package com.ashenmajo.simplereader.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.text.Html
import android.util.Log
import java.io.File
import java.util.zip.ZipFile

data class Book (
    val uri: Uri,
    val title: String,
    val author: String,
    val cover: Bitmap?,
    // dc:date，EPUB 里格式不统一（"2020"、"2020-05-01"、"2020-05-01T00:00:00Z" 都有），保留原始字符串
    val publishDate: String = "未知",
    // dc:description，可能含 HTML 标签，展示前需要剥掉
    val description: String = "未知",
    // dc:publisher
    val publisher: String = "未知",
    // dc:contributor，可能出现多个（译者、绘者、编者……）
    val contributors: List<String> = emptyList(),
    // dc:identifier，ISBN 或 UUID
    val identifier: String = "未知"
)
//epub 统一用 ZipFile 随机读取，避免每读一个文件都把整个压缩包从头扫一遍
private fun openZip(context: Context,uri: Uri): ZipFile{
    if (uri.scheme=="file"){
        return ZipFile(uri.path!!)
    }
    //content:// 的没法直接随机读，先复制到缓存，之后就不用再复制了
    val cacheFile=File(context.cacheDir,"book_${uri.toString().hashCode()}.epub")
    if (!cacheFile.exists()){
        context.contentResolver.openInputStream(uri)?.use {input->
            cacheFile.outputStream().use {output->
                input.copyTo(output)
            }
        }
    }
    return ZipFile(cacheFile)
}

private fun readFile(zip: ZipFile,path: String): String?{
    val entry=zip.getEntry(path)?:return null
    return zip.getInputStream(entry).use {it.readBytes().toString(Charsets.UTF_8)}
}

private fun readBytes(zip: ZipFile,path: String): ByteArray?{
    val entry=zip.getEntry(path)?:zip.entries().asSequence().firstOrNull {it.name.equals(path, ignoreCase = true)}
    if (entry==null) return null
    return zip.getInputStream(entry).use {it.readBytes()}
}

fun getOpfAndOpfDir(context: Context,uri: Uri): Pair<String, String>{
    val containerPath=openZip(context,uri).use {readFile(it,"META-INF/container.xml")}
    val opfPath= Regex("""full-path="([^"]+)"""").find(containerPath?:"")?.groupValues?.get(1)
    val opfDir=opfPath?.substringBeforeLast('/')
    return Pair(opfPath?:"",opfDir?:"")
}

fun readBookBasic(context: Context,uri: Uri): Book{
    val pair=getOpfAndOpfDir(context,uri)
    val opfPath=pair.first
    val opfDir=pair.second

    return openZip(context,uri).use {zip->
        val readOPF=readFile(zip,opfPath)?:return Book(uri,"未知","未知",null)
        val title= Regex("""<dc:title[^>]*>([^<]+)</dc:title>""").find(readOPF)?.groupValues?.get(1)?:"未知"
        val author= Regex("""<dc:creator[^>]*>([^<]+)</dc:creator>""").find(readOPF)?.groupValues?.get(1)?.trim()?:"未知"

        // 以下字段经常跨行、且值里含 HTML 实体或标签，统一用 DOT_MATCHES_ALL 抓取，再用 htmlToPlainText 剥掉
        val multiline = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        val publishDate = Regex("""<dc:date[^>]*>(.*?)</dc:date>""", multiline)
            .find(readOPF)?.groupValues?.get(1)?.let { normalizeDate(htmlToPlainText(it)) }?:"未知"
        val description = Regex("""<dc:description[^>]*>(.*?)</dc:description>""", multiline)
            .find(readOPF)?.groupValues?.get(1)?.let { htmlToPlainTextDeep(it) }.orEmpty()
        val publisher = Regex("""<dc:publisher[^>]*>(.*?)</dc:publisher>""", multiline)
            .find(readOPF)?.groupValues?.get(1)?.let { htmlToPlainText(it) }.orEmpty()
        val contributors = Regex("""<dc:contributor[^>]*>(.*?)</dc:contributor>""", multiline)
            .findAll(readOPF)
            .map { htmlToPlainText(it.groupValues[1]) }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()
        // 一本书常同时带 UUID 和 ISBN，优先取 ISBN
        val identifiers = Regex("""<dc:identifier[^>]*>(.*?)</dc:identifier>""", multiline)
            .findAll(readOPF)
            .map { htmlToPlainText(it.groupValues[1]) }
            .filter { it.isNotBlank() }
            .toList()
        val isbnPattern = Regex("""^(?:ISBN[:\s]*)?([0-9]{9}[0-9Xx]|[0-9]{13})$""", RegexOption.IGNORE_CASE)
        val identifier = identifiers.firstOrNull { isbnPattern.matches(it) } ?: identifiers.firstOrNull().orEmpty()
        val coverName= Regex("""<meta\s+name="cover"\s+content="([^"]+)"""").find(readOPF)?.groupValues?.get(1)
        Log.e("EPUB", coverName+"")
        val coverPath=if (coverName!=null){
            //这里会因为href和id的顺序问题导致找不到coverPath，所以改为了先找到item再提取href的方式
            val itemTag= Regex("""<item[^>]*id="$coverName"[^>]*>""").find(readOPF)?.value
            itemTag?.let { Regex("""href="([^"]+)"""").find(it)?.groupValues?.get(1)}

        }else{
            Regex("""<item[^>]*properties="[^"]*cover-image[^"]*"[^>]*href="([^"]+)"""").find(readOPF)?.groupValues?.get(1)
        }
        Log.e("EPUB", coverPath+"")
        val cover=if (coverPath!=null){
            val coverBytes=readBytes(zip,"$opfDir/$coverPath")
            if (coverBytes!=null) {
                BitmapFactory.decodeByteArray(coverBytes, 0, coverBytes.size)
            }else{
                null
            }
        }else{
            null
        }
        Book(
            uri, title, author, cover,
            publishDate = publishDate,
            description = description,
            publisher = publisher,
            contributors = contributors,
            identifier = identifier
        )
    }
}

fun parseChapter(context: Context, uri: Uri): List<String>{
    val idToHref=mutableMapOf<String,String>()

    return openZip(context,uri).use {zip->
        val containerPath=readFile(zip,"META-INF/container.xml")
        val opfPath= Regex("""full-path="([^"]+)"""").find(containerPath?:"")?.groupValues?.get(1)?:return emptyList()

        val readOPF=readFile(zip,opfPath)?:return  emptyList()
        val opfDir=opfPath.substringBeforeLast('/')

        Regex("""<item\s[^>]*/>""").findAll(readOPF).forEach {matchResult ->
            val id= Regex("""id="([^"]+)"""").find(matchResult.value)?.groupValues?.get(1)
            val href= Regex("""href="([^"]+)"""").find(matchResult.value)?.groupValues?.get(1)
            if (id!=null&&href!=null){
                idToHref[id]=href
            }
        }

        Log.e("EPUB", "idToHref =$idToHref")
        Log.e("EPUB", "opfContent=${opfPath}")
        val spineIdref=mutableListOf<String>()
        Regex("""<itemref\s[^>]*/>""").findAll(readOPF).forEach{matchResult ->
            val idRef= Regex("""idref="([^"]+)"""").find(matchResult.value)?.groupValues?.get(1)
            if (idRef!=null){
                spineIdref.add(idRef)
            }
        }
        val cheaterPath=mutableListOf<String>()
        for (idref in spineIdref){
            val href=idToHref[idref]
            if (href!=null){
                val path=if (opfDir.isEmpty()){
                    href
                }else{
                    "$opfDir/$href"
                }
                cheaterPath.add(path)
            }

        }
        cheaterPath
    }
}

fun readChapterText(context: Context,uri: Uri,chapterPath: String): String{
    val html=openZip(context,uri).use {readFile(it,chapterPath)}?:return ""
    val raw=Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString()
    return raw.split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n\n") { "　　$it" }
}

//必须用fromHtml把HTML解码，不然html实体会直接显示出来
private fun htmlToPlainText(value: String): String {
   return Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY)
        .toString()
        .replace('\u00A0', ' ')
        .trim()
}

// dc:date 写法五花八门（2020 / 2020-05 / 2020-05-01 / 2020-05-01T12:00:00Z / 2020年5月1日），
// 统一成 yyyy-MM-dd；只有年月或缺日时保留已有精度，一个数字都认不出就原样返回
private fun normalizeDate(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return text
    val match = Regex("""(\d{4})\D*(\d{1,2})?\D*(\d{1,2})?""").find(text) ?: return text
    val year = match.groupValues[1]
    val month = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 }
    val day = match.groupValues[3].toIntOrNull()?.takeIf { it in 1..31 }

    return when {
        month == null -> year
        day == null -> "$year-${month.toString().padStart(2, '0')}"
        else -> "$year-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
    }
}

// dc:description 常被整段二次转义（&lt;p&gt;简介&lt;/p&gt;）：Html.fromHtml 只解一层，
// 解完标签会变成字面文本 "<p>" 留在串里，看起来就像"标签没去掉"。
// 这里解两层，再把残留标签清掉，并规整空白。
private fun htmlToPlainTextDeep(value: String): String {
    var text = value
    repeat(2) {
        text = Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()
    }
    return text
        .replace(Regex("""<[^>]+>"""), " ")      // 去掉任何残留标签
        .replace('\u00A0', ' ')
        .replace(Regex("""[ \t]+"""), " ")       // 压缩行内空白，保留换行分段
        .replace(Regex("""\s*\n\s*"""), "\n")
        .replace(Regex("""\n{3,}"""), "\n\n")
        .trim()
}

fun readChapterContent(context: Context,uri: Uri,chapterPath: String): String{
    val html=openZip(context,uri).use {readFile(it,chapterPath)}?:return ""
    val tagTitle= Regex("""<title[^>]*>(.*?)</title>""",setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(
        html
    )
    var content=tagTitle?.groupValues?.get(1)?.let{htmlToPlainText(it)}

    if (content.isNullOrBlank()){
        val tagH = Regex("""<h[1-3][^>]*>(.*?)</h[1-3]>""", RegexOption.IGNORE_CASE).find(html)
        content=tagH?.groupValues?.get(1)?.let{htmlToPlainText(it)}?:" "
    }

    return content
}
