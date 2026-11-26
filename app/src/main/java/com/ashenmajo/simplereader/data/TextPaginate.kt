package com.ashenmajo.simplereader.data

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints


data class Page(val start: Int, val end: Int, val text: String)

fun textPaginate(text: String,textStyle: TextStyle,measurer: TextMeasurer,pageWidth: Int,pageHeight:Int): List<Page> {
    val page=mutableListOf<Page>()
    if (text.isEmpty()||pageWidth<=0||pageHeight<=0) return page
    val layout=measurer.measure(text,textStyle, constraints = Constraints(maxWidth = pageWidth))
    var line=0
    while (line < layout.lineCount){
        val top=layout.getLineTop(line)
        var lastLine=line
        while (lastLine+1 < layout.lineCount && layout.getLineBottom(lastLine+1)-top <= pageHeight){
            lastLine++
        }
        val start=layout.getLineStart(line)
        val end=layout.getLineEnd(lastLine,false)
        if (end>start) page+= Page(start,end,text.substring(start,end))
        line=lastLine+1
    }
    return page
}
