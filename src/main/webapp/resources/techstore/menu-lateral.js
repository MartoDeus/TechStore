(() => {
    const menu = document.getElementById("techstoreMenuLateral");
    for (const enlace of menu.querySelectorAll("a.ui-menuitem-link[href]")) {
        if (enlace.getAttribute("href") !== "#" && enlace.pathname === window.location.pathname) {
            enlace.setAttribute("aria-current", "page");
        }
    }
    const enlaceDashboard = document.querySelector(".techstore-dashboard-link");
    if (enlaceDashboard && enlaceDashboard.pathname === window.location.pathname) {
        enlaceDashboard.setAttribute("aria-current", "page");
    }

    // Atrás y Adelante pueden recuperar una copia con los grupos de una visita anterior.
    window.addEventListener("pageshow", (evento) => {
        if (evento.persisted) {
            const panel = PF("menuLateral");
            // Una animación suspendida al salir podría ocultar el grupo después de restaurarlo.
            panel.menuContent.finish();
            panel.restoreState();
        }
    });
})();
