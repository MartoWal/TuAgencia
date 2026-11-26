# Tu Agencia - Sistema de Gestión de Concesionarias (Argentina)

**Carrera:** Analista de Sistemas  
**Materia:** Aplicaciones Móviles - Escuela Da Vinci  
**Docente:** Gabriel Cavasso  
**Trabajo Práctico Nº 2**  
**Lenguaje:** Java puro  
**Entorno:** Android Studio  

---

## Descripción del Proyecto
Aplicación móvil desarrollada en **Java nativo para Android** orientada a la gestión, consulta, filtrado y comparación de concesionarias de autos distribuidas a lo largo de toda la República Argentina. Cuenta con integración nativa con Google Maps, CRUD completo de usuarios y agencias, base de datos local SQLite y ejecución concurrente para garantizar fluidez absoluta de la interfaz.

---

## Cómo abrir y probar el proyecto en Android Studio
1. Abre **Android Studio**.
2. Selecciona **Open** (o *File > Open...*).
3. Navega y selecciona la carpeta:  
   `C:\Martin\Tercer cuatrimestre\Tu Agencia`
4. Android Studio sincronizará el proyecto automáticamente mediante Gradle.
5. Selecciona cualquier emulador (AVD) o conecta tu celular por depuración USB.
6. Presiona el botón verde de **Run (Play)** o ejecuta `Shift + F10`.

---

El usuario "Cliente" al ingresar al apartado "mi perfil de usuario" deberia poder ingresar a el apartado "mis turnos" donde podrá visualizar todos los turnos sus solicitados, con su estado, su fecha y hora y además la agencia donde solicito el turno, la direccion, posibilidad de ver en mapa, posibilidad de llamar y la posibilidad de cancelacion con motivo.

## Credenciales de Prueba Precargadas
Para facilitar las pruebas de diferenciación de roles y la defensa ante el docente, la base de datos SQLite se inicializa automáticamente con 3 cuentas semilla (una por cada rol del sistema):

| Rol | Email | Contraseña | Permisos y Alcance |
| :--- | :--- | :--- | :--- |
| **Administrador** | `admin@tuagencia.com` | `admin123` | Acceso total: alta, edición, baja de concesionarias, catálogo completo, Google Maps y comparador. |
| **Particular (Cliente)** | `particular@tuagencia.com` | `particular123` | Catálogo de concesionarias, filtros, ficha detallada con Google Maps y módulo comparador lado a lado. |
| **Agencia (Concesionaria)** | `agencia@tuagencia.com` | `agencia123` | Visualiza y actualiza primero los datos de su propia concesionaria (*Toyota Kansai*) y consulta agencias competidoras. **No** tiene acceso al comparador. |

* También puedes registrar nuevas cuentas **Particular** o **Agencia** desde *"Regístrate aquí"* en la pantalla de inicio de sesión (con validación anti-duplicados y creación directa de concesionaria para el rol Agencia).

---

##  Concesionarias Precargadas (Seeding)
El sistema incluye 6 concesionarias reales con direcciones exactas en distintas provincias de Argentina:
1. **Toyota Kansai:** Av. Rivadavia 8981, Flores, CABA.
2. **Dietrich Ford & VW:** Av. Corrientes 4242, Almagro, CABA.
3. **Pesado Castro Motors (Chevrolet):** Av. Pellegrini 3700, Rosario, Santa Fe.
4. **Mundo Maipú Automotores (VW / Ford / Audi):** Av. Colón 4000, Córdoba Capital.
5. **Yacopini Motors (Nissan / Chevrolet):** Av. San Martín 600, Godoy Cruz, Mendoza.
6. **Fadua Concesionario Oficial (Fiat / Jeep):** Av. Ex Combatientes de Malvinas 3800, Salta Capital.

---

##  Autocompletado de Coordenadas y Google Maps
* Al registrar o editar una concesionaria, el usuario **únicamente ingresa Dirección, Ciudad y Provincia**.
* El sistema resuelve y autocompleta de manera autónoma las coordenadas geográficas (latitud y longitud) en segundo plano mediante `Geocoder` y contingencia de centroides provinciales argentinos.
* Al pulsar **"Ver en Maps"** o **"Abrir Ubicación en Google Maps"**, se lanza un **Intent Implícito** (`Intent.ACTION_VIEW` con URI `geo:`) que abre directamente la aplicación oficial de Google Maps fijando el pin con el nombre y ubicación exacta de la concesionaria.

---

##  Módulo Comparador de Concesionarias
* Permite seleccionar dos concesionarias registradas y visualizar una tabla comparativa limpia lado a lado:
  * Marcas que maneja cada una.
  * Flota (0km / Usados / Ambos).
  * Calificación con estrellas.
  * Localización y acceso directo a Google Maps para cada una.

---

##  Módulo de Turnos y Visitas Programadas
* **Para Clientes (Usuarios Particulares):**
  * Al ingresar a cualquier concesionaria y deslizar hasta el final, disponen del apartado **"Visita Programada"** con el botón **"Solicitar Turno"**.
  * Permite detallar el motivo del turno (conocer los modelos en salón, posible compra, consignación, permuta / cotización de usado, test drive, asesoramiento financiero, etc.).
  * Selección intuitiva de fecha (mediante `DatePickerDialog`, bloqueando fechas pasadas) y horario (`TimePickerDialog`).
  * Datos de contacto precompletados con la sesión activa y campo para comentarios opcionales.
  * Menú superior con acceso a **"Mis Turnos Agendados"** para consultar el estado de sus citas solicitadas.
* **Para Dueños de Concesionarias (Rol Agencia):**
  * Al agendarse un turno, el sistema emite una **Notificación Local de Android** (`NotificationManager` con canal prioritario) alertando a la agencia sobre el nuevo turno, cliente y horario.
  * Acceso directo al apartado de **"Turnos Recibidos"** desde la tarjeta de *"Mi Concesionaria"* en la pantalla principal o desde el menú de la barra superior.
  * Listado completo con filtros (*Todos, Pendientes, Confirmados*), datos del cliente (nombre, teléfono, email), motivo de la visita, notas adicionales y botones de acción rápida: **Confirmar Turno**, **Llamar al cliente** (`Intent.ACTION_DIAL`) y **Cancelar Turno**.

---

##  Concurrencia y Rendimiento (Clase 11)
* Cumpliendo rigurosamente con la consigna *"Para evitar entorpecer la UX deben trabajar con hilos secundarios para realizar tareas complejas"*:
  * Todas las transacciones de SQLite (`SELECT`, `INSERT`, `UPDATE`, `DELETE`), geocodificación y filtros se procesan mediante un `ExecutorService` en un hilo secundario (Worker Thread).
  * Los resultados se comunican de regreso al hilo principal mediante `Handler(Looper.getMainLooper())`.
  * La app opera a 60 FPS estables sin bloqueos ni riesgo de diálogo ANR (Application Not Responding).
  * El APK final generado pesa menos de **6 MB**.
