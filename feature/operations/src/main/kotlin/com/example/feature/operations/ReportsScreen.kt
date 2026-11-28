package com.example.feature.operations

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.MetricTile
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaLoadingState
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.GeneratedReportData
import com.example.core.model.ReportType

@Composable
fun ReportsAnalyticsPane(
  workspace: OperationsWorkspaceState,
  selectedType: ReportType,
  report: GeneratedReportData?,
  isGenerating: Boolean,
  projectFilterId: String?,
  fromDate: String,
  toDate: String,
  viewModel: OperationsViewModel,
) {
  val strings = LocalAppStrings.current
  var fromInput by rememberSaveable(fromDate) { mutableStateOf(fromDate) }
  var toInput by rememberSaveable(toDate) { mutableStateOf(toDate) }

  val csvExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv"),
  ) { uri ->
    if (uri != null) {
      viewModel.exportCurrentReportToCsv(uri)
    }
  }

  val pdfExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    if (uri != null) {
      viewModel.exportCurrentReportToPdf(uri)
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    contentPadding = PaddingValues(bottom = RayaSpacing.xl),
  ) {
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        ReportType.entries.forEach { type ->
          FilterChip(
            selected = selectedType == type,
            onClick = { viewModel.selectReportType(type) },
            label = { Text(strings.reportLabel(type)) },
            modifier = Modifier.testTag("report_chip_${type.name}"),
          )
        }
      }
    }

    item {
      RayaCard {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          Text(strings.reportFilters, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          if (workspace.projects.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            ) {
              FilterChip(
                selected = projectFilterId == null,
                onClick = { viewModel.setReportFilters(null, fromInput, toInput) },
                label = { Text(strings.allProjects) },
              )
              workspace.projects.forEach { p ->
                FilterChip(
                  selected = projectFilterId == p.id,
                  onClick = { viewModel.setReportFilters(p.id, fromInput, toInput) },
                  label = { Text(p.name) },
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = fromInput,
              onValueChange = { fromInput = it },
              label = { Text(strings.fromDate) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = toInput,
              onValueChange = { toInput = it },
              label = { Text(strings.toDate) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = { viewModel.setReportFilters(projectFilterId, fromInput, toInput) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("generate_report_button"),
            ) {
              Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.generateReport)
            }
          }
        }
      }
    }

    if (isGenerating && report == null) {
      item {
        RayaLoadingState(strings.generateReport)
      }
    } else if (report != null) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.reportLabel(report.type),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = report.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            OutlinedButton(
              onClick = { pdfExportLauncher.launch("${report.type.name.lowercase()}.pdf") },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("export_report_pdf_button"),
            ) {
              Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.exportPdf)
            }
            Button(
              onClick = { csvExportLauncher.launch("${report.type.name.lowercase()}.csv") },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("export_report_csv_button"),
            ) {
              Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.exportCsv)
            }
          }
        }
      }

      if (report.summaryMetrics.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            report.summaryMetrics.forEach { (label, value) ->
              MetricTile(
                title = label,
                value = value,
                icon = Icons.Outlined.Assessment,
                modifier = Modifier.width(190.dp),
              )
            }
          }
        }
      }

      item {
        RayaCard {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
              .padding(horizontal = RayaSpacing.sm, vertical = RayaSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            report.headers.forEach { header ->
              Text(
                text = header,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      if (report.rows.isEmpty()) {
        item {
          RayaCard {
            Text(
              text = "—",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(RayaSpacing.md),
            )
          }
        }
      } else {
        itemsIndexed(report.rows) { idx, row ->
          RayaCard(modifier = Modifier.testTag("report_row_$idx")) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = RayaSpacing.sm, vertical = RayaSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              ) {
                row.forEach { cell ->
                  Text(
                    text = formatAppDigits(cell),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
          }
        }
      }
    }
  }
}
