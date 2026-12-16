package com.example.realremoteapp

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private companion object {
        const val ADMIN_PIN = "2580"
    }

    private var tapCounter = 0
    private var lastTapMillis = 0L

    private val screenCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val intent = Intent(this, ScreenShareService::class.java).apply {
                putExtra("result_code", result.resultCode)
                putExtra("data", result.data)
            }
            ContextCompat.startForegroundService(this, intent)
            if (result.resultCode == Activity.RESULT_OK) {
                showCnDialog("已允许", "屏幕共享权限已开启")
                statusTv.text = "状态：屏幕共享已开启"
            } else {
                showCnDialog("已取消", "未授予屏幕共享权限")
                statusTv.text = "状态：屏幕共享已取消"
            }
        }

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            RecordStorage.saveEvent(this, "NOTIFICATION_PERMISSION", "Granted=$granted")
            launchScreenCapturePrompt()
        }

    private lateinit var statusTv: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(40, 48, 40, 48)
        }

        // Tap logo 5 times within 2 seconds to open PIN ("2580")
        val logoImage = ImageView(this).apply {
            setImageResource(android.R.drawable.sym_def_app_icon)
            layoutParams = LinearLayout.LayoutParams(180, 180)
            setOnClickListener { onLogoTapped() }
        }

        val headingTv = TextView(this).apply {
            text = "远程控制与记录"
            textSize = 22f
            setPadding(0, 20, 0, 24)
        }

        val btnControlPerm = Button(this).apply {
            text = "允许远程控制权限"
            setOnClickListener { askControlPermissionCn() }
        }

        val btnScreenPerm = Button(this).apply {
            text = "允许屏幕共享权限"
            setOnClickListener { askScreenSharePermissionCn() }
        }

        val btnSendTap = Button(this).apply {
            text = "执行测试点击 (500, 800)"
            setOnClickListener {
                val svc = ControlAccessibilityService.activeInstance
                if (svc != null) {
                    svc.executeTap(500f, 800f)
                    statusTv.text = "状态：已执行测试点击 (500, 800)"
                } else {
                    RecordStorage.saveEvent(this@MainActivity, "TAP_FAILED", "Accessibility not active")
                    showCnDialog("提示", "请先在设置中开启无障碍权限")
                }
            }
        }

        val btnShareInvite = Button(this).apply {
            text = "分享连接链接"
            setOnClickListener {
                RecordStorage.saveEvent(this@MainActivity, "INVITE_SHARED", "Shared room link")
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "请打开连接加入远程会话：https://example.com/session")
                }
                startActivity(Intent.createChooser(sendIntent, "分享链接"))
            }
        }

        statusTv = TextView(this).apply {
            text = "状态：就绪"
            textSize = 14f
            setPadding(0, 24, 0, 0)
        }

        root.addView(logoImage)
        root.addView(headingTv)
        root.addView(btnControlPerm)
        root.addView(btnScreenPerm)
        root.addView(btnSendTap)
        root.addView(btnShareInvite)
        root.addView(statusTv)

        setContentView(root)
    }

    private fun onLogoTapped() {
        val now = System.currentTimeMillis()
        if (now - lastTapMillis > 2000L) {
            tapCounter = 0
        }
        lastTapMillis = now
        tapCounter++

        if (tapCounter >= 5) {
            tapCounter = 0
            openPinLockDialog()
        }
    }

    private fun openPinLockDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "请输入4位密码"
        }

        AlertDialog.Builder(this)
            .setTitle("管理员验证")
            .setMessage("请输入管理密码以打开记录控制台")
            .setView(input)
            .setPositiveButton("确认") { _, _ ->
                if (input.text.toString().trim() == ADMIN_PIN) {
                    RecordStorage.saveEvent(this, "ADMIN_UNLOCKED", "PIN verified")
                    startActivity(Intent(this, AdminDashboardActivity::class.java))
                } else {
                    RecordStorage.saveEvent(this, "ADMIN_PIN_WRONG", "Wrong PIN entered")
                    showCnDialog("密码错误", "请重新输入")
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun askControlPermissionCn() {
        RecordStorage.saveEvent(this, "REQUEST_CONTROL_PERM", "Opened accessibility settings prompt")
        AlertDialog.Builder(this)
            .setTitle("权限请求")
            .setMessage("请允许“远程控制助手”的无障碍权限，以便执行远程操作并记录日志。")
            .setPositiveButton("允许") { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun askScreenSharePermissionCn() {
        RecordStorage.saveEvent(this, "REQUEST_SCREEN_PERM", "Opened screen share prompt")
        AlertDialog.Builder(this)
            .setTitle("权限请求")
            .setMessage("请允许通知与屏幕共享权限，以便保持服务运行并捕获屏幕。")
            .setPositiveButton("允许") { _, _ ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        return@setPositiveButton
                    }
                }
                launchScreenCapturePrompt()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun launchScreenCapturePrompt() {
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenCaptureLauncher.launch(mgr.createScreenCaptureIntent())
    }

    private fun showCnDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("确定", null)
            .show()
    }
}
