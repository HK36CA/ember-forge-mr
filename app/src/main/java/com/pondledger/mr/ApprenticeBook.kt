package com.pondledger.mr

import android.content.SharedPreferences
import androidx.compose.runtime.*

internal enum class BookView { COURSES, INDEX, TOPICS, ARTICLE }

/** Reading is UI state only. No lesson action is dispatched to the active contract or its wallet. */
internal class ApprenticeBook(private val prefs:SharedPreferences){
    private val prior=if(prefs.getBoolean("first_kiln_done",false))setOf(SmithCourse.FIRST.key) else emptySet()
    var earned by mutableStateOf(prefs.getStringSet("smith_courses",emptySet()).orEmpty().toSet()+prior)
        private set
    var read by mutableStateOf(prefs.getStringSet("smith_read",emptySet()).orEmpty().toSet())
        private set
    private var lastCourse by mutableStateOf(prefs.getString("smith_last",null))
    val suggested:SmithCourse? get()=SmithCourse.entries.firstOrNull{it.key==lastCourse && it.key !in earned}
        ?: SmithCourse.entries.firstOrNull{it.key !in earned}
    var view by mutableStateOf<BookView?>(null)
        private set
    val open get()=view!=null
    var source by mutableStateOf("")
        private set
    var topic by mutableStateOf("")
        private set
    var step by mutableIntStateOf(0)
    var leaf by mutableIntStateOf(0)
    var returnToClass by mutableStateOf(false)
        private set
    var fromIndex by mutableStateOf(false)
        private set
    val recent get()=prefs.getString("smith_recent",null)
    val recentPage get()=prefs.getInt("smith_recent_page",0).coerceIn(0,2)
    fun started(course:SmithCourse){
        lastCourse=course.key
        prefs.edit().putString("smith_last",course.key).apply()
    }
    fun complete(course:SmithCourse){
        earned=earned+course.key
        prefs.edit().putStringSet("smith_courses",earned).apply()
    }
    fun school(){
        returnToClass=false
        fromIndex=false
        view=BookView.COURSES
    }
    fun openAt(id:String,index:Boolean=false){
        returnToClass=view==BookView.COURSES
        source=id
        leaf=0
        fromIndex=index
        topic=id
        step=0
        view=if(index)BookView.INDEX else BookView.ARTICLE
    }
    fun directory(){
        leaf=0
        fromIndex=true
        view=BookView.INDEX
    }
    fun topics(first:String,page:Int=0){
        topic=first
        leaf=page
        fromIndex=true
        view=BookView.TOPICS
    }
    fun article(key:String,at:Int=0){
        topic=key
        step=at.coerceIn(0,2)
        view=BookView.ARTICLE
    }
    fun rememberPlace(){
        if(view==BookView.ARTICLE)prefs.edit().putString("smith_recent",topic).putInt("smith_recent_page",step).apply()
    }
    fun finishReading(){
        read=read+topic
        prefs.edit().putStringSet("smith_read",read).apply()
    }
    fun dismiss(){
        rememberPlace()
        view=null
        returnToClass=false
    }
}
