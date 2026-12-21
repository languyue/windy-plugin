package com.zj.gyl.windy.toolWindow

import com.intellij.ide.ui.LafManager
import com.intellij.ide.ui.LafManagerListener
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.IconLoader
import com.intellij.openapi.util.ScalableIcon
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.JBColor
import com.intellij.ui.content.ContentFactory
import com.intellij.util.IconUtil
import com.zj.gyl.windy.services.entity.Constants
import com.zj.gyl.windy.toolWindow.windows.LoginUIWindow
import com.zj.gyl.windy.toolWindow.windows.WindyUIWindow
import java.awt.Component
import java.awt.Graphics
import javax.swing.Icon
import javax.swing.JPanel
import kotlin.math.roundToInt

/**
 * ToolWindow 入口：根据登录态创建登录页或业务页。
 * 侧边栏 Logo 使用设计提供的 black-logo.svg / white-logo.svg（按明暗主题选择），
 * 并缩放到平台规范的 13x13，主题切换时通过项目消息总线刷新，避免全局监听器泄漏。
 */
class WindyToolWindowFactory : ToolWindowFactory {

    /** 按当前明暗主题选择侧边栏 Logo：浅色主题用黑色版，深色主题用白色版。 */
    private fun getIconForCurrentTheme(): Icon {
        val path = if (JBColor.isBright()) "/icons/black-logo.svg" else "/icons/white-logo.svg"
        val icon = IconLoader.getIcon(path, WindyToolWindowFactory::class.java)
        val maxSide = maxOf(icon.iconWidth, icon.iconHeight).coerceAtLeast(1)
        val scaled = IconUtil.scale(icon, null, SIDEBAR_ICON_SIZE.toFloat() / maxSide)
        // 素材宽高比不是 1:1（32x30），缩放后需居中放入 13x13 以符合平台规范
        return SquareIcon(scaled, SIDEBAR_ICON_SIZE)
    }

    override fun init(toolWindow: ToolWindow) {
        toolWindow.setIcon(getIconForCurrentTheme())
        val project = toolWindow.project
        // LafManagerListener.TOPIC 的广播方向为 NONE，事件只发给 Application messageBus，
        // 订阅 project.messageBus 收不到；连接挂在 project 上，项目关闭时自动释放。
        ApplicationManager.getApplication().messageBus.connect(project)
            .subscribe(LafManagerListener.TOPIC, object : LafManagerListener {
                override fun lookAndFeelChanged(source: LafManager) {
                    ApplicationManager.getApplication().invokeLater {
                        if (!project.isDisposed) {
                            toolWindow.setIcon(getIconForCurrentTheme())
                        }
                    }
                }
            })
    }

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val token = PropertiesComponent.getInstance().getValue(Constants.WINDY_TOKEN_KEY)
        val window: JPanel = if (token.isNullOrEmpty()) {
            LoginUIWindow(toolWindow).getContent()
        } else {
            WindyUIWindow(toolWindow).getContent()
        }
        val content = ContentFactory.getInstance().createContent(window, null, false)
        toolWindow.contentManager.addContent(content)
    }

    override fun shouldBeAvailable(project: Project) = true

    companion object {
        private const val SIDEBAR_ICON_SIZE = 13
    }

    /**
     * 侧边栏图标：必须是 [ScalableIcon]。
     * 2026.3 起平台绘制 ToolWindow 按钮时会把图标强转为 ScalableIcon 并调用 scale()，
     * 仅实现 Icon 会在注册 ToolWindow 时抛出 ClassCastException 导致窗口无法打开。
     */
    private class SquareIcon(private val delegate: Icon, private val size: Int) : ScalableIcon {
        override fun getScale(): Float = 1f

        override fun getIconWidth(): Int = size

        override fun getIconHeight(): Int = size

        override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
            val dx = (size - delegate.iconWidth) / 2
            val dy = (size - delegate.iconHeight) / 2
            delegate.paintIcon(c, g, x + dx, y + dy)
        }

        override fun scale(scaleFactor: Float): Icon {
            if (scaleFactor == 1f) return this
            val scaledDelegate = if (delegate is ScalableIcon) {
                delegate.scale(delegate.scale * scaleFactor)
            } else {
                IconUtil.scale(delegate, null, scaleFactor)
            }
            return SquareIcon(scaledDelegate, maxOf(1, (size * scaleFactor).roundToInt()))
        }
    }
}
