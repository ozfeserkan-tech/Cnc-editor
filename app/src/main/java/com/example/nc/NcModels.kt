package com.example.nc

enum class MachineType(val displayName: String) {
    MILL_3AXIS("3-Eksen Freze"),
    LATHE_2AXIS("2-Eksen Torna"),
}

enum class ControllerDialect(val displayName: String, val description: String) {
    FANUC_ISO("Fanuc (ISO)", "Standart G00-G03, G81/G83 çevrimleri, (yorum)"),
    FANUC_ROBODRILL("Fanuc Robodrill", "Yüksek hızlı delik/kılavuz G84/G83, AI Nano G05.1"),
    HAAS_CNC("Haas CNC", "Haas G-kod kuralları, G83 gagalama ve M97 alt program"),
    MAZAK_ISO("Mazak (Mazatrol ISO)", "Mazak EIA/ISO işleme merkezi ve torna çevrimleri"),
    OKUMA_OSP("Okuma (OSP)", "Okuma OSP G15 H1 ofseti, LAP torna ve delik çevrimleri"),
    MAKINO_PRO("Makino (Pro3 / Pro6)", "Yüksek hassasiyetli kalıpçı SGI.5 ve Fanuc uyumlu ISO"),
    FADAL_CNC88("Fadal (CNC 88)", "Fadal Format 1/2, E1-E48 iş parçası sıfırlama"),
    SIEMENS_SINUMERIK("Siemens Sinumerik", "CYCLE81/CYCLE83 desteği, ; noktalı virgül yorum"),
}

data class Vec3(val x: Float, val y: Float, val z: Float)

enum class SegmentKind {
    RAPID,
    LINEAR,
    ARC_CW,
    ARC_CCW,
    DRILL,
}

data class ToolpathSegment(
    val start: Vec3,
    val end: Vec3,
    val kind: SegmentKind,
    val toolNumber: Int,
    val lineIndex: Int,
    val feed: Float,
    val spindleRpm: Int,
    val gCodeLabel: String,
    val displayPosEnd: Vec3,
    val cumulativeDist: Float,
)

data class DrillHoleMarker(
    val x: Float,
    val y: Float,
    val zTop: Float,
    val zBottom: Float,
    val toolNumber: Int,
    val lineIndex: Int,
    val cycleCode: String,
)

enum class DiagnosticSeverity {
    ERROR,
    WARNING,
    INFO,
}

data class NcDiagnostic(
    val lineIndex: Int,
    val lineLabel: String,
    val severity: DiagnosticSeverity,
    val title: String,
    val detail: String,
)

data class ParsedProgram(
    val segments: List<ToolpathSegment>,
    val holes: List<DrillHoleMarker>,
    val diagnostics: List<NcDiagnostic>,
    val boundsMin: Vec3,
    val boundsMax: Vec3,
    val toolsUsed: List<Int>,
    val totalCutLength: Float,
    val totalRapidLength: Float,
    val estimatedTimeSec: Float,
    val lineCount: Int,
)
