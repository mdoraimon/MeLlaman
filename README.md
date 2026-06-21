# Me llaman

Este repositorio contiene dos implementaciones:

- Una **PWA publicable en GitHub Pages**, en la raíz del repositorio.
- El MVP nativo de Android, dentro de `app/`.

## PWA para GitHub Pages

La PWA funciona sin dependencias ni proceso de compilación. Incluye selector de
minutos, contacto configurable, cuenta atrás, bloqueo de pantalla activo cuando
el navegador lo permite, sonido, vibración, pantalla de llamada entrante, modo
offline e instalación en la pantalla de inicio.

### Publicar

1. Crea un repositorio en GitHub y sube el contenido de esta carpeta.
2. Usa la rama `main`.
3. En GitHub, abre **Settings → Pages**.
4. En **Build and deployment**, selecciona **GitHub Actions**.
5. Ejecuta el workflow **Publicar PWA en GitHub Pages**, o haz un nuevo push.

La URL tendrá normalmente el formato:

`https://TU-USUARIO.github.io/NOMBRE-DEL-REPOSITORIO/`

Para probarla localmente, sirve la raíz con cualquier servidor HTTP estático.
No abras `index.html` directamente como archivo, porque los service workers
requieren HTTPS o `localhost`.

> La web no puede garantizar una activación exacta si Android suspende o cierra
> el navegador. Para mejorar la fiabilidad, instálala y déjala abierta en la
> pantalla de cuenta atrás.

## Aplicación Android

MVP de una aplicación Android que programa una llamada simulada para escapar de
una conversación incómoda. Funciona totalmente en local y no solicita acceso a
contactos ni a Internet.

## Funciones incluidas

- Selección rápida de 1, 2, 5 o 10 minutos; 2 minutos por defecto.
- Minutos personalizados entre 1 y 60.
- Nombre configurable para la persona que llama.
- Alarma exacta aunque la aplicación se cierre.
- Timbre, vibración y notificación de llamada entrante.
- Pantalla entrante sobre la pantalla de bloqueo cuando Android lo permite.
- Acciones para responder, rechazar y cancelar.
- Pantalla de llamada en curso con contador.

## Abrir y ejecutar

1. Instala Android Studio con Android SDK 35 y JDK 17.
2. Abre esta carpeta como proyecto.
3. Deja que Android Studio sincronice Gradle. La primera sincronización
   descargará el wrapper y las dependencias oficiales.
4. Ejecuta `app` en un dispositivo con Android 8 o posterior.

En el primer uso, Android solicitará permiso para notificaciones y para
programar alarmas exactas. En Android 14 o posterior también puede ser
necesario activar manualmente el permiso de pantalla completa desde el botón
que aparece en la aplicación.

## Nota sobre Android 14+

Si el sistema no concede el permiso de pantalla completa, la aplicación
mantiene el timbre, la vibración y una notificación urgente con las acciones de
responder y rechazar. La disponibilidad exacta depende de la versión de Android
y de las restricciones del fabricante.
