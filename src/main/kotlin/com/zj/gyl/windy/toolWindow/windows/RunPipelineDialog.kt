package com.zj.gyl.windy.toolWindow.windows

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.components.JBLabel
import com.intellij.ui.dsl.builder.Align
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.JBUI
import com.zj.gyl.windy.services.DataLoadListener
import com.zj.gyl.windy.services.WindyApplicationService
import com.zj.gyl.windy.services.entity.PipelineDto
import com.zj.gyl.windy.services.entity.ServiceDto
import java.awt.Dimension
import javax.swing.JComponent
import javax.swing.SwingUtilities

/**
 * 运行流水线对话框：在已选服务下加载可选流水线与分支，确认后由调用方触发执行。
 * 分支下拉框可编辑，也支持直接输入分支名。
 */
class RunPipelineDialog(
    project: Project,
    private val service: ServiceDto,
    private val windyService: WindyApplicationService,
    private val onAuthExpired: () -> Unit
) : DialogWrapper(project) {

    private val pipelineCombo = ComboBox<PipelineDto>(emptyArray())
    private val branchCombo = ComboBox<String>(emptyArray()).apply {
        isEditable = true
        maximumRowCount = 20
    }

    var selectedPipeline: PipelineDto? = null
        private set
    var selectedBranch: String = ""
        private set

    init {
        title = "运行流水线"
        setOKButtonText("运行")
        setCancelButtonText("取消")
        init()
        loadOptions()
    }

    override fun createCenterPanel(): JComponent {
        val fieldWidth = JBUI.scale(360)
        pipelineCombo.preferredSize = Dimension(fieldWidth, pipelineCombo.preferredSize.height)
        branchCombo.preferredSize = Dimension(fieldWidth, branchCombo.preferredSize.height)
        return panel {
            row("服务") {
                cell(JBLabel(service.serviceName))
            }
            row("流水线") {
                cell(pipelineCombo).align(Align.FILL)
            }
            row("分支") {
                cell(branchCombo).align(Align.FILL)
            }
            row {
                comment("可从下拉列表选择，也可直接输入分支名")
            }
        }
    }

    private fun loadOptions() {
        windyService.asyncPipelineList(service.serviceId, object : DataLoadListener {
            override fun load() {
                SwingUtilities.invokeLater {
                    val pipelines = windyService.pipelineList.orEmpty()
                    val previous = pipelineCombo.selectedItem as? PipelineDto
                    pipelineCombo.removeAllItems()
                    pipelines.forEach { pipelineCombo.addItem(it) }
                    val restored = pipelines.firstOrNull { it.pipelineId == previous?.pipelineId }
                        ?: pipelines.firstOrNull()
                    if (restored != null) pipelineCombo.selectedItem = restored
                }
            }

            override fun expire() = handleExpire()
        })
        windyService.asyncPipelineBranches(service.serviceId, object : DataLoadListener {
            override fun load() {
                SwingUtilities.invokeLater {
                    val branches = windyService.branchList.orEmpty()
                    branchCombo.removeAllItems()
                    branches.forEach { branchCombo.addItem(it) }
                    val defaultBranch = branches.firstOrNull().orEmpty()
                    branchCombo.selectedItem = defaultBranch
                    branchCombo.editor.item = defaultBranch
                }
            }

            override fun expire() = handleExpire()
        })
    }

    private fun handleExpire() {
        SwingUtilities.invokeLater {
            if (isShowing) {
                close(CANCEL_EXIT_CODE)
            } else {
                dispose()
            }
            onAuthExpired()
        }
    }

    private fun selectedBranchValue(): String {
        val editorValue = branchCombo.editor?.item as? String
        val value = editorValue ?: branchCombo.selectedItem as? String
        return value?.trim().orEmpty()
    }

    override fun doValidate(): ValidationInfo? {
        if (pipelineCombo.selectedItem == null) {
            return ValidationInfo("请选择要运行的流水线", pipelineCombo)
        }
        if (selectedBranchValue().isEmpty()) {
            return ValidationInfo("请选择或输入运行分支", branchCombo)
        }
        return null
    }

    override fun doOKAction() {
        val pipeline = pipelineCombo.selectedItem as? PipelineDto ?: return
        val branch = selectedBranchValue()
        if (branch.isEmpty()) return
        selectedPipeline = pipeline
        selectedBranch = branch
        super.doOKAction()
    }
}
