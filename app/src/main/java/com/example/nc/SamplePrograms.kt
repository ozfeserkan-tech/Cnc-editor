package com.example.nc

data class SampleProgramTemplate(
    val name: String,
    val machineType: MachineType,
    val dialect: ControllerDialect,
    val latheDiameterMode: Boolean,
    val code: String,
)

object SamplePrograms {
    val templates = listOf(
        SampleProgramTemplate(
            name = "Freze 3D Kontur & Delik (Fanuc)",
            machineType = MachineType.MILL_3AXIS,
            dialect = ControllerDialect.FANUC_ISO,
            latheDiameterMode = false,
            code = """
%
O1001 (3-EKSEN FREZE ORNEK PARCA)
G21 G17 G90 G40 G80
(--- TAKIM 1: 12MM PARMAK FREZE KABA ---)
T01 M06
S3500 M03
G00 X0 Y0 Z25.0
G00 X10.0 Y10.0 Z5.0
G01 Z-4.0 F250
G01 X70.0 Y10.0 F600
G03 X80.0 Y20.0 I0 J10.0
G01 X80.0 Y50.0
G03 X70.0 Y60.0 I-10.0 J0
G01 X20.0 Y60.0
G02 X10.0 Y50.0 R10.0
G01 X10.0 Y10.0
G00 Z20.0

(--- TAKIM 2: 6MM FINISH KANAL ---)
T02 M06
S4800 M03
G00 X25.0 Y25.0 Z5.0
G01 Z-6.5 F220
G01 X65.0 Y25.0 F480
G03 X65.0 Y45.0 I0 J10.0
G01 X25.0 Y45.0
G03 X25.0 Y25.0 I0 J-10.0
G00 Z22.0

(--- TAKIM 3: 8MM MATKAP DELIK DONGUSU ---)
T03 M06
S2200 M03
G00 X15.0 Y15.0 Z15.0
G83 X15.0 Y15.0 Z-14.0 R3.0 Q4.0 F180
X75.0 Y15.0
X75.0 Y55.0
X15.0 Y55.0
G80
G00 Z30.0
M05
M30
%
            """.trimIndent(),
        ),
        SampleProgramTemplate(
            name = "Torna Kademe & Radyüs (Fanuc)",
            machineType = MachineType.LATHE_2AXIS,
            dialect = ControllerDialect.FANUC_ISO,
            latheDiameterMode = true,
            code = """
%
O2002 (2-EKSEN TORNA MIL PROFILI)
G21 G18 G90 G99
(--- TAKIM 1: KABA DIS CAP KALEMI ---)
T0101
S1600 M03
G00 X64.0 Z5.0
G00 X56.0 Z2.0
G01 Z-45.0 F0.25
G00 X60.0 Z2.0
G00 X48.0 Z2.0
G01 Z-25.0 F0.22
G00 X62.0 Z5.0

(--- TAKIM 2: FINISH PROFIL & RADYUS ---)
T0202
S2400 M03
G00 X20.0 Z3.0
G01 Z0.0 F140
G01 X32.0 Z0.0
G01 X36.0 Z-2.0
G01 Z-20.0
G02 X46.0 Z-25.0 R5.0
G01 X52.0 Z-25.0
G03 X56.0 Z-27.0 R2.0
G01 Z-46.0
G01 X64.0 Z-46.0
G00 X70.0 Z15.0
M05
M30
%
            """.trimIndent(),
        ),
        SampleProgramTemplate(
            name = "Siemens Sinumerik Cep & CYCLE83",
            machineType = MachineType.MILL_3AXIS,
            dialect = ControllerDialect.SIEMENS_SINUMERIK,
            latheDiameterMode = false,
            code = """
; SIEMENS SINUMERIK FREZE PROGRAMI
G21 G17 G90
T="T1"
M06
S4000 M03
G00 X0 Y0 Z20
G00 X15 Y15 Z5
G01 Z-5 F300
G01 X65 Y15 F650
G03 X65 Y55 I0 J20
G01 X15 Y55
G03 X15 Y15 I0 J-20
G00 Z25

T="T2"
M06
S1800 M03
G00 X40 Y35 Z12
CYCLE83(12, 3, 2, -16, 0, 4)
G00 Z30
M30
            """.trimIndent(),
        ),
        SampleProgramTemplate(
            name = "Hata Analizi Demo Programı",
            machineType = MachineType.MILL_3AXIS,
            dialect = ControllerDialect.FANUC_ISO,
            latheDiameterMode = false,
            code = """
%
O9999 (ORNEK HATA YAKALAMA TESTI)
G21 G17 G90
T01 M06
G00 X10 Y10 Z20
G00 Z-3.0 (UYARI: G00 ILE NEGATIF Z INISI!)
G01 X50 Y10 (HATA: F ILERLEME VE M03 DEVIR YOK)
S2500 M03
G02 X60 Y20 R2.0 F300 (HATA: R COK KUCUK)
G01 X60 Y50 F400
G00 Z25
            """.trimIndent(),
        ),
        SampleProgramTemplate(
            name = "Robodrill Yüksek Hız & Delik",
            machineType = MachineType.MILL_3AXIS,
            dialect = ControllerDialect.FANUC_ROBODRILL,
            latheDiameterMode = false,
            code = """
%
O3005 (FANUC ROBODRILL HIZLI DELIK & CEP)
G21 G17 G90 G40 G80
T01 M06 (10MM KARBUR PARMAK FREZE)
S8000 M03
G05.1 Q1
G00 X15.0 Y15.0 Z15.0
G01 Z-3.5 F900
G01 X75.0 Y15.0 F1800
G03 X85.0 Y25.0 I0 J10.0
G01 X85.0 Y55.0
G03 X75.0 Y65.0 I-10.0 J0
G01 X15.0 Y65.0
G03 X5.0 Y55.0 I0 J-10.0
G01 X5.0 Y25.0
G03 X15.0 Y15.0 I10.0 J0
G05.1 Q0
G00 Z25.0

T02 M06 (M8 KILAVUZ / MATKAP)
S2800 M03
G00 X25.0 Y40.0 Z15.0
G81 X25.0 Y40.0 Z-12.0 R3.0 F320
X45.0 Y40.0
X65.0 Y40.0
G80
G00 Z30.0
M05
M30
%
            """.trimIndent(),
        ),
        SampleProgramTemplate(
            name = "Fadal CNC 88 Kalıp Konturu",
            machineType = MachineType.MILL_3AXIS,
            dialect = ControllerDialect.FADAL_CNC88,
            latheDiameterMode = false,
            code = """
%
O4010 (FADAL CNC 88 E1 OFSET KALIP)
G90 G17 G21 E1
T01 M06
S4200 M03
G00 X0 Y0 Z20.0
G00 X12.0 Y12.0 Z4.0
G01 Z-5.0 F280
G01 X68.0 Y12.0 F720
G01 X68.0 Y48.0
G01 X12.0 Y48.0
G01 X12.0 Y12.0
G00 Z20.0
T02 M06
S3200 M03
G83 X40.0 Y30.0 Z-15.0 R2.5 Q3.5 F160
G80
G00 Z30.0
M05
M30
%
            """.trimIndent(),
        ),
    )
}
