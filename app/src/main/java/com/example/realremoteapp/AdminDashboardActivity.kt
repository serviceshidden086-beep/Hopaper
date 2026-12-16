package com.example.realremoteapp

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AdminDashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 36)
        }

        val titleTv = TextView(this).apply {
            text = "管理控制台 - 记录中心"
            textSize = 20f
        }

        val clearBtn = Button(this).apply {
            text = "清空全部记录"
        }

        val recordsTv = TextView(this).apply {
            textSize = 13f
            setPadding(0, 20, 0, 20)
        }

        val scrollView = ScrollView(this).apply {
            addView(recordsTv)
        }

        fun loadLogs() {
            val items = RecordStorage.getAllEvents(this)
            recordsTv.text = if (items.isEmpty()) {
                "暂无记录"
            } else {
                items.joinToString("\n\n") {
                    "[${it.time}] ${it.event}\n${it.info}"
                }
            }
        }

        clearBtn.setOnClickListener {
            RecordStorage.clearAllEvents(this)
            loadLogs()
        }

        loadLogs()
        root.addView(titleTv)
        root.addView(clearBtn)
        root.addView(scrollView)
        setContentView(root)
    }
}
