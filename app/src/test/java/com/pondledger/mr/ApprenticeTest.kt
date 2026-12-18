package com.pondledger.mr

import com.pondledger.mr.content.*
import org.junit.Assert.*
import org.junit.Test

class ApprenticeTest {
    @Test fun everyPracticeEndsThroughItsOwnActions(){
        for(course in SmithCourse.entries.drop(1)){
            var drill=FirstKiln.start(course)
            assertEquals(0,drill.position)
            assertEquals(drill,drill.offer().ring().choose(KilnStep.FINISHED))
            repeat(course.count){step->
                assertEquals(step,drill.position)
                val expected=drill.step
                drill=when(expected){
                    KilnStep.STRIKE->drill.strike(false,false)
                    KilnStep.OFFER->drill.offer()
                    else->drill.choose(expected)
                }
            }
            assertEquals(KilnStep.FINISHED,drill.step)
            assertTrue(drill.result.isNotBlank())
            assertEquals(drill,drill.offer().strike(true,true).choose(KilnStep.SELL))
        }
    }

    @Test fun everyScreenAndLessonHasAReadableTopic(){
        assertEquals(fieldGuide.sumOf{it.rows.size},guideById.size)
        for(id in Page.entries.map(::guideFor)+SmithCourse.entries.map{it.article}){
            val item=guideById.getValue(id)
            assertTrue(sectionFor(id).rows.contains(item))
            assertTrue((0..2).all { item.copyAt(it).isNotBlank() })
        }
    }
}
