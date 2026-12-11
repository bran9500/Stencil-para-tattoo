# Capas Stencil

App Android para dividir un diseño de tatuaje por tonos (2 a 6 capas) y verlo capa por capa: de lo más claro a lo más oscuro.

- Abrir cualquier imagen (o compartirla a la app desde la galería)
- Quitar el fondo automáticamente y tocar huecos para borrarlos
- Ajustar número de tonos, punto de piel y cortes entre capas
- Ver: ir sumando / solo esta capa; real, gris plano, guía (rosado = sin tinta), original; fantasma y contorno
- Guardar en la galería (Pictures/Capas): capas transparentes y guías
- 🧩 Piezas (Stencil Lab): sube las piezas originales de un diseño grande; la app las ubica solas dentro de la completa (OpenCV), cada una se abre en su pestaña con todo su detalle y sus capas, y "Rearmar en alta" pega ese detalle en la completa

La APK se compila sola con GitHub Actions en cada push a `main` y queda en **Releases**.

Creada por Brandon Poveda (ktrsis.ink).
