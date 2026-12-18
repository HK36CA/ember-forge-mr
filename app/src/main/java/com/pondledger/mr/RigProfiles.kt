package com.pondledger.mr

import android.content.SharedPreferences
import kotlin.math.abs

/** Installation data lives outside ForgeSave. No Stage coordinates, input history or raw device IDs. */
internal class RigProfiles(private val prefs:SharedPreferences) {
    val primary get()=prefs.getInt("primary",1).coerceIn(0,1)
    fun prefer(side:Int){prefs.edit().putInt("primary",side).apply()}
    private fun tag(id:Long)=java.security.MessageDigest.getInstance("SHA-256")
        .digest("ember.tool.v1/$id".toByteArray()).take(16).joinToString(""){"%02x".format(it)}
    fun matches(side:Int,id:Long)=prefs.getString("bound$side",null)==tag(id)
    fun forget(side:Int){prefs.edit().remove("bound$side").apply()}
    fun save(side:Int,id:Long,c:HammerCalibration) {
        val q=c.rotation
        val d=c.offset
        val value=listOf(c.mount.name,c.visibility.name,c.ready,q.x,q.y,q.z,q.w,d.x,d.y,d.z).joinToString("|")
        prefs.edit().putString("bound$side",tag(id)).putString("alignment$side",value).apply()
    }
    fun read(side:Int,id:Long):HammerCalibration {
        if(!matches(side,id))return HammerCalibration()
        return runCatching {
            val values=requireNotNull(prefs.getString("alignment$side",null)).split('|')
            require(values.size==10)
            fun float(i:Int)=values[i].toFloat().also{require(it.isFinite())}
            fun distance(i:Int)=float(i).also{require(abs(it)<=.25f)}
            HammerCalibration(TrackerMount.valueOf(values[0]),
                requireNotNull(HammerRotation.normalized(float(3),float(4),float(5),float(6))),
                Point(distance(7),distance(8),distance(9)),HammerVisibility.valueOf(values[1]),values[2].toBooleanStrict())
        }.getOrElse{HammerCalibration()}
    }
}

/** Require a full second of *new*, consecutive tracker samples. Average hemisphere-aligned rotations. */
internal class AlignmentHold {
    private var first:HammerSample?=null
    private var last=0L
    private var epoch=0L
    private var sum=HammerRotation(0f,0f,0f,0f)
    var progress=0f
        private set
    fun reset(){first=null;progress=0f}
    fun offer(s:HammerSample,generation:Long):HammerPose? {
        val q=s.pose.rotation
        val a=first
        if(a!=null && generation==epoch && s.at<=last)return null
        val r=a?.pose?.rotation ?: q
        val dot=r.x*q.x+r.y*q.y+r.z*q.z+r.w*q.w
        val delta=s.pose.position-(a?.pose?.position ?: s.pose.position)
        if(a==null || generation!=epoch || s.at-last>96L || delta.dot(delta)>.025f*.025f || abs(dot)<.99813f){
            first=s;epoch=generation;last=s.at;sum=q;progress=0f
            return null
        }
        last=s.at
        val f=if(dot<0f)-1f else 1f
        sum=HammerRotation(sum.x+q.x*f,sum.y+q.y*f,sum.z+q.z*f,sum.w+q.w*f)
        progress=((s.at-a.at)/1000f).coerceIn(0f,1f)
        if(progress<1f)return null
        val mean=HammerRotation.normalized(sum.x,sum.y,sum.z,sum.w) ?:return null
        return HammerPose(s.pose.position,mean)
    }
}
