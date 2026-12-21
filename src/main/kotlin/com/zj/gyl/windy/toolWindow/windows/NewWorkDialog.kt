package com.zj.gyl.windy.toolWindow.windows

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.zj.gyl.windy.services.WindyApplicationService
import com.zj.gyl.windy.services.entity.WorkTask
import java.awt.Dimension
import javax.swing.JComponent

/**
 * 新增工作项对话框：从已缓存的需求/缺陷中选择关联项，支持校验与统一主题样式。
 */
class NewWorkDialog(
    project: Project,
    windyService: WindyApplicationService
) : DialogWrapper(project) {

    private class RelatedItem(val id: String, val name: String) {
        override fun toString(): String = name
    }

    private var nameArea: JBTextArea? = null
    private var descriptionArea: JBTextArea? = null
    private var relatedCombo: ComboBox<RelatedItem>? = null

    private val relatedItems: List<RelatedItem> = buildList {
        windyService.demandPage?.getList().orEmpty().forEach {
            add(RelatedItem(it.demandId, "[需求] ${it.demandName}"))
        }
        windyService.bugPage?.getList().orEmpty().forEach {
            add(RelatedItem(it.bugId, "[缺陷] ${it.bugName}"))
        }
    }

    var workTask: WorkTask? = null
        private set

    init {
        title = "新增工作项"
        setOKButtonText("创建")
        setCancelButtonText("取消")
        init()
    }

    override fun createCenterPanel(): JComponent {
        val nameField = JBTextArea(3, 32)
        val descField = JBTextArea(4, 32)
        val combo = ComboBox(relatedItems.toTypedArray()).apply {
            maximumRowCount = 12
        }
        nameArea = nameField
        descriptionArea = descField
        relatedCombo = combo

        return panel {
            row("工作项名称") {
                cell(JBScrollPane(nameField).apply {
                    preferredSize = Dimension(JBUI.scale(360), JBUI.scale(76))
                })
            }
            row("关联需求/缺陷") {
                cell(combo)
            }
            row("工作项描述") {
                cell(JBScrollPane(descField).apply {
                    preferredSize = Dimension(JBUI.scale(360), JBUI.scale(104))
                })
            }
            if (relatedItems.isEmpty()) {
                row {
                    cell(
                        JBLabel("暂无可关联的需求/缺陷，请先刷新列表后重试").apply {
                            foreground = UIUtil.getContextHelpForeground()
                        }
                    )
                }
            }
        }
    }

    override fun doValidate(): ValidationInfo? {
        if (nameArea?.text?.isBlank() != false) {
            return ValidationInfo("请输入工作项名称", nameArea)
        }
        if (relatedCombo?.selectedItem == null) {
            return ValidationInfo("请选择关联的需求或缺陷", relatedCombo)
        }
        return null
    }

    override fun doOKAction() {
        val selected = relatedCombo?.selectedItem as? RelatedItem ?: return
        workTask = WorkTask(
            descriptionArea?.text?.trim().orEmpty(),
            nameArea?.text?.trim().orEmpty(),
            selected.id
        )
        super.doOKAction()
    }
}
