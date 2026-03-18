// No necesitamos importar ResourceLocation si usamos tus métodos estáticos de ResLoader
const ResLoader = Java.type('net.alnv.javareforged.API.utils.ResLoader');

function renderHome(gui, mouseX, mouseY) {
    // 1. Usamos tu método estático: NameSpaceAndPatch(String, String)
    // Esto devuelve un objeto ResLoader listo para tu clase Draw
    let miLogo = ResLoader.NameSpaceAndPatch("javareforged", "textures/logo.png");

    // 2. Ejecutamos el Builder de Draw
    // Firma: image(ResLoader texture, float x, float y, float width, float height)
    Draw.image(miLogo, 50, 50, 100, 100)
        .draw(gui);
}