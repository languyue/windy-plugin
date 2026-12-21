package com.zj.gyl.windy.toolWindow.windows

import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.util.IconLoader
import com.intellij.openapi.wm.ToolWindow
import com.intellij.ui.components.ActionLink
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPasswordField
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBTextField
import com.intellij.util.IconUtil
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.zj.gyl.windy.services.WindyApplicationService
import com.zj.gyl.windy.services.entity.Constants
import com.zj.gyl.windy.services.entity.LoginParam
import com.zj.gyl.windy.services.exception.AuthException
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.Icon
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.SwingUtilities

/**
 * 登录页：遵循 IDEA 原生表单风格。
 * 使用平台组件、字体层级与主题色，自动适配明暗主题、HiDPI 与经典/新 UI。
 */
class LoginUIWindow(val toolWindow: ToolWindow) {

    private val project get() = toolWindow.project

    fun getContent(): JPanel {
        toolWindow.setTitleActions(emptyList())
        val properties = PropertiesComponent.getInstance()

        val errorLabel = JBLabel(" ").apply {
            foreground = JBUI.CurrentTheme.NotificationError.foregroundColor()
        }
        val userInput = JBTextField().apply {
            text = properties.getValue(Constants.WINDY_USER_KEY).orEmpty()
        }
        val passwordInput = JBPasswordField()
        val loginButton = JButton("登录")

        fun showError(message: String) {
            errorLabel.text = message.ifEmpty { " " }
        }

        fun submit() {
            showError("")
            doLogin(
                userInput.text.trim(),
                String(passwordInput.password),
                loginButton,
                ::showError
            )
        }

        userInput.addActionListener { submit() }
        passwordInput.addActionListener { submit() }
        loginButton.addActionListener { submit() }

        // 纵向排列标签与输入框：输入框占满表单宽度，登录按钮与输入框等宽
        val form = JBPanel<JBPanel<*>>(GridBagLayout()).apply { isOpaque = false }
        val field = GridBagConstraints()
        field.gridx = 0
        field.weightx = 1.0
        field.fill = GridBagConstraints.HORIZONTAL

        field.gridy = 0
        field.insets = JBUI.insets(0, 0, 4, 0)
        form.add(JBLabel("用户名"), field)

        field.gridy = 1
        field.insets = JBUI.insets(0, 0, 12, 0)
        form.add(userInput, field)

        field.gridy = 2
        field.insets = JBUI.insets(0, 0, 4, 0)
        form.add(JBLabel("密码"), field)

        field.gridy = 3
        field.insets = JBUI.insets(0, 0, 4, 0)
        form.add(passwordInput, field)

        field.gridy = 4
        field.insets = JBUI.insets(0, 0, 8, 0)
        form.add(errorLabel, field)

        field.gridy = 5
        field.insets = JBUI.insets(0, 0, 8, 0)
        form.add(loginButton, field)

        field.gridy = 6
        field.weightx = 0.0
        field.fill = GridBagConstraints.NONE
        field.anchor = GridBagConstraints.WEST
        field.insets = JBUI.insets(0)
        form.add(ActionLink("服务配置") { openSettingsDialog() }, field)

        // 表单宽度由外层 BoxLayout 控制：随面板宽度自适应，最宽 MAX_FORM_WIDTH。
        // 不用 columns 固定文本域首选宽度，否则面板略窄时 GridBagLayout 会把整列压缩到最小宽度（输入框变小）。
        val formHolder = object : JBPanel<JBPanel<*>>() {
            override fun getMaximumSize(): Dimension {
                return Dimension(JBUI.scale(MAX_FORM_WIDTH), preferredSize.height)
            }
        }
        formHolder.layout = BorderLayout()
        formHolder.isOpaque = false
        formHolder.add(form, BorderLayout.CENTER)

        val column = JBPanel<JBPanel<*>>().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
            border = JBUI.Borders.empty(16)
        }
        column.add(Box.createVerticalGlue())
        column.add(brandPanel())
        column.add(Box.createVerticalStrut(JBUI.scale(16)))
        formHolder.alignmentX = Component.CENTER_ALIGNMENT
        column.add(formHolder)
        column.add(Box.createVerticalGlue())

        val root = JBPanel<JBPanel<*>>(BorderLayout())
        root.add(column, BorderLayout.CENTER)
        return root
    }

    /**
     * 品牌区：Logo + 标题 + 副标题，垂直居中排列。
     */
    private fun brandPanel(): JPanel {
        val brand = JBPanel<JBPanel<*>>(GridBagLayout()).apply { isOpaque = false }
        val gbc = GridBagConstraints()
        gbc.gridx = 0
        gbc.anchor = GridBagConstraints.CENTER

        gbc.gridy = 0
        gbc.insets = JBUI.insets(0, 0, 8, 0)
        brand.add(JBLabel(scaledLogo(JBUI.scale(44))), gbc)

        gbc.gridy = 1
        gbc.insets = JBUI.insets(0, 0, 4, 0)
        brand.add(JBLabel("登录 Windy").apply { font = JBFont.h2() }, gbc)

        gbc.gridy = 2
        gbc.insets = JBUI.insets(0)
        brand.add(JBLabel("管理需求、缺陷、任务与流水线").apply {
            font = JBFont.small()
            foreground = UIUtil.getContextHelpForeground()
        }, gbc)
        return brand.apply {
            alignmentX = Component.CENTER_ALIGNMENT
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        }
    }

    private fun scaledLogo(targetSize: Int): Icon {
        val icon = IconLoader.getIcon("/icons/windy.svg", javaClass)
        val scale = if (icon.iconWidth > 0) targetSize.toFloat() / icon.iconWidth else 1f
        return IconUtil.scale(icon, null, scale)
    }

    private fun doLogin(
        name: String,
        password: String,
        button: JButton?,
        showError: (String) -> Unit
    ) {
        val properties = PropertiesComponent.getInstance()
        val server = properties.getValue(Constants.WINDY_SERVER_KEY)
        if (server.isNullOrBlank()) {
            showError("服务地址未设置，请先点击下方“服务配置”")
            return
        }
        if (name.isEmpty() || password.isEmpty()) {
            showError("请输入用户名和密码")
            return
        }
        button?.isEnabled = false
        button?.text = "登录中..."
        val windyService = ApplicationManager.getApplication().getService(WindyApplicationService::class.java)
        ApplicationManager.getApplication().executeOnPooledThread {
            val result = try {
                windyService.userLogin(LoginParam(name, password))
            } catch (e: AuthException) {
                logger<LoginUIWindow>().warn("login failed: ${e.message}")
                null
            } catch (e: Exception) {
                logger<LoginUIWindow>().warn("login failed", e)
                null
            }
            SwingUtilities.invokeLater {
                button?.isEnabled = true
                button?.text = "登录"
                val token = result?.token
                if (!token.isNullOrBlank()) {
                    properties.setValue(Constants.WINDY_USER_KEY, name)
                    properties.setValue(Constants.WINDY_TOKEN_KEY, token)
                    switchToBusinessPage()
                } else {
                    showError("登录失败，请检查服务地址或用户名密码")
                }
            }
        }
    }

    private fun openSettingsDialog() {
        val properties = PropertiesComponent.getInstance()
        val dialog = SettingsDialog(project, properties.getValue(Constants.WINDY_SERVER_KEY))
        if (dialog.showAndGet()) {
            dialog.server?.let { properties.setValue(Constants.WINDY_SERVER_KEY, it) }
        }
    }

    private fun switchToBusinessPage() {
        SwingUtilities.invokeLater {
            val contentManager = toolWindow.contentManager
            val content = contentManager.factory.createContent(WindyUIWindow(toolWindow).getContent(), null, false)
            contentManager.removeAllContents(true)
            contentManager.addContent(content)
        }
    }

    companion object {
        private const val MAX_FORM_WIDTH = 400
    }
}
