package com.zj.gyl.windy.toolWindow.ui

import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.Color
import java.awt.Component
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import javax.swing.Icon
import javax.swing.JTable
import javax.swing.table.DefaultTableCellRenderer

private val SUCCESS = JBColor(0x2E7D32, 0x6AAB73)
private val INFO_BLUE = JBColor(0x1565C0, 0x548AF7)
private val NEUTRAL = JBColor(0x757575, 0xA0A0A0)
private val DANGER = JBColor(0xC62828, 0xE5534B)
private val WARNING = JBColor(0xEF6C00, 0xF0A45D)

/**
 * 根据状态名称推断语义颜色，使用 JBColor 自动适配明暗主题。
 */
fun statusColor(statusName: String): Color {
    val text = statusName.lowercase()
    return when {
        containsAny(text, "忽略") -> WARNING
        containsAny(text, "完成", "成功", "done", "closed", "已解决", "已上线", "通过", "已合并") -> SUCCESS
        containsAny(text, "失败", "阻塞", "异常", "error", "驳回") -> DANGER
        containsAny(text, "进行", "处理中", "开发中", "测试", "验证", "progress", "doing", "运行") -> INFO_BLUE
        containsAny(text, "关闭", "取消", "拒绝", "停止", "cancel", "reject", "空闲", "废弃", "未执行") -> NEUTRAL
        else -> WARNING
    }
}

private fun containsAny(text: String, vararg keywords: String) = keywords.any { text.contains(it) }

/**
 * 状态圆点图标：矢量绘制，支持 HiDPI 缩放。
 */
private class StatusDotIcon(private val color: Color) : Icon {
    private val diameter = JBUI.scale(8)

    override fun getIconWidth(): Int = diameter

    override fun getIconHeight(): Int = diameter

    override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.color = color
            g2.fillOval(x, y, diameter, diameter)
        } finally {
            g2.dispose()
        }
    }
}

/**
 * 状态列渲染器：语义色圆点 + 平台默认文字色。
 * 选中态的前景/背景沿用 JBTable 原生渲染，保证与 IDE 主题一致。
 */
class StatusCellRenderer : DefaultTableCellRenderer() {

    override fun getTableCellRendererComponent(
        table: JTable,
        value: Any?,
        isSelected: Boolean,
        hasFocus: Boolean,
        row: Int,
        column: Int
    ): Component {
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
        val statusName = value?.toString().orEmpty()
        text = statusName
        icon = if (statusName.isEmpty()) null else StatusDotIcon(statusColor(statusName))
        iconTextGap = JBUI.scale(6)
        if (!isSelected) {
            foreground = table.foreground
        }
        border = JBUI.Borders.empty(0, 8)
        return this
    }
}

/**
 * 优先级列渲染器：按 高/中/低 使用语义色，选中态沿用平台选中前景。
 */
class PriorityCellRenderer : DefaultTableCellRenderer() {
    override fun getTableCellRendererComponent(
        table: JTable,
        value: Any?,
        isSelected: Boolean,
        hasFocus: Boolean,
        row: Int,
        column: Int
    ): Component {
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
        if (!isSelected) {
            foreground = when (value?.toString()) {
                "高" -> DANGER
                "中" -> WARNING
                "低" -> NEUTRAL
                else -> UIUtil.getContextHelpForeground()
            }
        }
        border = JBUI.Borders.empty(0, 8)
        return this
    }
}

/**
 * 名称列渲染器：保留主题默认前景色，并统一单元格左右留白。
 */
class PrimaryCellRenderer : DefaultTableCellRenderer() {
    override fun getTableCellRendererComponent(
        table: JTable,
        value: Any?,
        isSelected: Boolean,
        hasFocus: Boolean,
        row: Int,
        column: Int
    ): Component {
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
        border = JBUI.Borders.empty(0, 8)
        return this
    }
}

/**
 * 次要信息列渲染器（如 ID）：使用主题的辅助文字色，选中态使用选中前景色。
 */
class MutedCellRenderer : DefaultTableCellRenderer() {
    override fun getTableCellRendererComponent(
        table: JTable,
        value: Any?,
        isSelected: Boolean,
        hasFocus: Boolean,
        row: Int,
        column: Int
    ): Component {
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
        if (!isSelected) {
            foreground = UIUtil.getContextHelpForeground()
        }
        border = JBUI.Borders.empty(0, 8)
        return this
    }
}
