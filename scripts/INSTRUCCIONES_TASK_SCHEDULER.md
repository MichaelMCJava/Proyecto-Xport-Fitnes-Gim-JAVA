# Backup automático con el Programador de Tareas de Windows

El backup genera `C:\Backups\XportFitnessGym\XportFitnessGym_AAAA-MM-DD_HH-mm-ss.zip`
con todo el proyecto **excepto** `target\`, `.git\` y los `.war`. Conserva los últimos 14 backups.

## Archivos
- `scripts\backup_proyecto.ps1`: lógica del backup (parámetros `-Destino` y `-Retener`).
- `scripts\backup_proyecto.bat`: lanzador para el Programador de Tareas.

## 1. Probar manualmente
```powershell
cd "C:\Users\JuanVic\Desktop\VS CODE\proyecto-xport-fitnes-gim-utp"
scripts\backup_proyecto.bat
dir C:\Backups\XportFitnessGym
```
Si PowerShell bloquea el script, el `.bat` ya usa `-ExecutionPolicy Bypass` (no cambia la política del sistema).

## 2. Programar con `schtasks` (todos los días a las 22:00)
**Importante:** la ruta del proyecto tiene espacios (`VS CODE`), por eso va entre comillas escapadas. El primer bloque es solo para **CMD** (`^` continúa la línea en CMD; en PowerShell no funciona). Este comando fue validado en este equipo (la tarea se crea con estado "Listo" y a las 22:00).

CMD:
```bat
schtasks /Create /TN "Backup Xport Fitness Gym" /SC DAILY /ST 22:00 /RL LIMITED /F ^
  /TR "\"C:\Users\JuanVic\Desktop\VS CODE\proyecto-xport-fitnes-gim-utp\scripts\backup_proyecto.bat\""
```
PowerShell (una sola línea, mismas comillas):
```powershell
cmd /c 'schtasks /Create /TN "Backup Xport Fitness Gym" /SC DAILY /ST 22:00 /RL LIMITED /F /TR "\"C:\Users\JuanVic\Desktop\VS CODE\proyecto-xport-fitnes-gim-utp\scripts\backup_proyecto.bat\""'
```
Variantes:
- Cada hora: `/SC HOURLY /MO 1`
- Lunes a viernes: `/SC WEEKLY /D MON,TUE,WED,THU,FRI /ST 22:00`
- Al iniciar sesión: `/SC ONLOGON`

Comandos útiles:
```bat
schtasks /Run    /TN "Backup Xport Fitness Gym"     :: ejecutar ahora
schtasks /Query  /TN "Backup Xport Fitness Gym" /V /FO LIST   :: ver estado y último resultado
schtasks /Delete /TN "Backup Xport Fitness Gym" /F  :: eliminar la tarea
```
> La tarea solo corre si el usuario tiene la sesión iniciada (comportamiento por defecto). Para que corra aunque no haya sesión, agrega `/RU <usuario> /RP <contraseña>` o créala desde la interfaz gráfica.

## 3. Alternativa con la interfaz gráfica
1. `Win + R` → `taskschd.msc`.
2. **Crear tarea básica…** → nombre "Backup Xport Fitness Gym" → desencadenador (diario, 22:00).
3. Acción **Iniciar un programa** → Programa: la ruta completa a `scripts\backup_proyecto.bat`.
4. En **Iniciar en**, escribe la carpeta `scripts` del proyecto (sin comillas).
5. Finalizar. Clic derecho → **Ejecutar** para probar.

## 4. Comprobar y restaurar
- Resultado: en `schtasks /Query ... /V` el campo *Último resultado* debe ser `0`.
- Restaurar: descomprime el `.zip` donde quieras (`Expand-Archive <zip> -DestinationPath <carpeta>`). La carpeta `.git` no va incluida: el historial vive en el repositorio remoto.
- Otro destino o retención: añade argumentos en `/TR`, por ejemplo `... backup_proyecto.bat -Destino D:\Respaldos -Retener 30`.
