package com.superdenot.powerguard.ui.widget
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
/** Corner-only instrument ticks; the XML outer shell owns the continuous border. */
internal object WidgetBezelRenderer {
    fun render(width:Int,height:Int,color:Int,density:Float):Bitmap {
        val w=width.coerceAtLeast(64); val h=height.coerceAtLeast(48)
        return Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas=Canvas(bitmap); val stroke=(1.5f*density).coerceAtLeast(1f)
            val inset=5f*density; val tick=5f*density
            val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color=color; style=Paint.Style.STROKE; strokeWidth=stroke; strokeCap=Paint.Cap.SQUARE }
            val corners=listOf(Triple(inset,inset,1f to 1f),Triple(w-inset,inset,-1f to 1f),Triple(inset,h-inset,1f to -1f),Triple(w-inset,h-inset,-1f to -1f))
            corners.forEach { (x,y,d) ->
                canvas.drawLine(x,y,x+tick*d.first,y,paint); canvas.drawLine(x,y,x,y+tick*d.second,paint)
                paint.style=Paint.Style.FILL
                canvas.drawCircle(x+2f*density*d.first,y+2f*density*d.second,1f*density,paint)
                paint.style=Paint.Style.STROKE
            }
        }
    }
}
