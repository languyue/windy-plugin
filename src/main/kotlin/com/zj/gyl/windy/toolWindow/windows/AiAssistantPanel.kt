package com.zj.gyl.windy.toolWindow.windows

import com.intellij.icons.AllIcons
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.zj.gyl.windy.toolWindow.ui.WindyNotifier
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JButton
import javax.swing.JPanel

/**
 * AI 助手入口面板。
 * 后续接入真实 AI 能力时，只需在构造时将 [onSubmit] 替换为具体的服务调用即可，
 * 无需改动工具窗口的布局与入口逻辑。
 */
class AiAssistantPanel(
    private val project: Project,
    private val onSubmit: (String) -> Unit = { prompt ->
        WindyNotifier.info(
            project,
            "AI 助手",
            "AI 能力开发中，敬请期待（已收到输入：${prompt.take(20)}）"
        )
    }
) {

    fun getContent(): JPanel {
        val root = JBPanel<JBPanel<*>>(BorderLayout())
        root.border = JBUI.Borders.empty(12)

        val content = JBPanel<JBPanel<*>>(GridBagLayout()).apply { isOpaque = false }
        val gbc = GridBagConstraints()
        gbc.gridx = 0
        gbc.anchor = GridBagConstraints.CENTER

        gbc.gridy = 0
        gbc.insets = JBUI.insets(0, 0, 8, 0)
        content.add(JBLabel(AllIcons.Actions.Lightning), gbc)

        gbc.gridy = 1
        gbc.insets = JBUI.insets(0, 0, 4, 0)
        content.add(JBLabel("AI 助手").apply { font = JBFont.h3() }, gbc)

        gbc.gridy = 2
        gbc.insets = JBUI.insets(0)
        content.add(JBLabel("即将上线，将支持需求/缺陷分析、流水线诊断、提交信息生成等能力").apply {
            font = JBFont.small()
            foreground = UIUtil.getContextHelpForeground()
        }, gbc)

        val center = JBPanel<JBPanel<*>>(GridBagLayout()).apply { isOpaque = false }
        val centerConstraints = GridBagConstraints()
        centerConstraints.gridx = 0
        centerConstraints.gridy = 0
        centerConstraints.weightx = 1.0
        centerConstraints.weighty = 1.0
        centerConstraints.anchor = GridBagConstraints.CENTER
        center.add(content, centerConstraints)

        val input = JBTextArea(3, 30).apply {
            lineWrap = true
            wrapStyleWord = true
        }
        val inputScroll = JBScrollPane(input).apply {
            preferredSize = Dimension(JBUI.scale(200), JBUI.scale(84))
        }
        val sendButton = JButton("发送")
        sendButton.addActionListener {
            val prompt = input.text.trim()
            if (prompt.isEmpty()) {
                WindyNotifier.info(project, "AI 助手", "请输入内容")
            } else {
                onSubmit(prompt)
                input.text = ""
            }
        }

        val bottom = JBPanel<JBPanel<*>>(BorderLayout(0, JBUI.scale(6))).apply { isOpaque = false }
        bottom.add(
            JBLabel("输入你的问题").apply {
                font = JBFont.small()
                foreground = UIUtil.getContextHelpForeground()
            },
            BorderLayout.NORTH
        )
        bottom.add(inputScroll, BorderLayout.CENTER)
        val buttonPanel = JPanel(FlowLayout(FlowLayout.RIGHT, 0, 0)).apply {
            isOpaque = false
        }
        buttonPanel.add(sendButton)
        bottom.add(buttonPanel, BorderLayout.SOUTH)

        root.add(center, BorderLayout.CENTER)
        root.add(bottom, BorderLayout.SOUTH)
        return root
    }
}
