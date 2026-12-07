package com.acs.oboeruapp.features.jlpt.data.mapper

import com.acs.oboeruapp.db.Curriculum_unit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType

internal fun Curriculum_unit.toDomain(): CurriculumUnit = CurriculumUnit(
    id = id,
    level = JlptLevel.fromString(jlpt_level),
    moduleType = JlptModuleType.fromString(module_type),
    unitNumber = unit_number.toInt(),
    title = title,
    subtitle = subtitle,
    itemCount = item_count.toInt(),
    isFree = is_free != 0L,
    sortOrder = sort_order.toInt(),
)
