package com.zj.gyl.windy.toolWindow.windows

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.components.JBTextField
import com.intellij.ui.dsl.builder.Align
import com.intellij.ui.dsl.builder.panel
import javax.swing.JComponent

/**
 * 服务地址配置对话框，使用原生 DialogWrapper 与 Kotlin UI DSL，
 * 自动适配明暗主题、字体缩放与 HiDPI。
 */
class SettingsDialog(
    project: Project,
    private val initialServer: String?
) : DialogWrapper(project) {

    private var addressField: JBTextField? = null

    var server: String? = null
        private set

    init {
        title = "服务配置"
        setOKButtonText("保存")
        setCancelButtonText("取消")
        init()
    }

    override fun createCenterPanel(): JComponent {
        val field = JBTextField(35).apply {
            text = initialServer.orEmpty()
        }
        addressField = field
        return panel {
            row("服务地址") {
                cell(field)
                    .align(Align.FILL)
            }
            row {
                comment("例如：http://127.0.0.1:8080（末尾的 / 会自动去除）")
            }
        }
    }

    override fun doValidate(): ValidationInfo? {
        val text = addressField?.text?.trim().orEmpty()
        if (text.isEmpty()) {
            return ValidationInfo("请输入服务地址", addressField)
        }
        if (!text.startsWith("http://") && !text.startsWith("https://")) {
            return ValidationInfo("服务地址需以 http:// 或 https:// 开头", addressField)
        }
        return null
    }

    override fun doOKAction() {
        server = addressField?.text?.trim()?.trimEnd('/')
        super.doOKAction()
    }
}
