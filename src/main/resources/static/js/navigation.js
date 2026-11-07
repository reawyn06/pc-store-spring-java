'use strict';
(() => {
    const header = document.querySelector('.site-header');
    if (!header) return;
    if (document.body.classList.contains('home-page')) {
        const syncSticky = () => {
            const nav = header.querySelector('.nav-links');
            const retract = window.matchMedia('(max-width: 800px)').matches && nav
                ? nav.getBoundingClientRect().top - header.getBoundingClientRect().top : 30;
            header.style.setProperty('--header-retract', `-${Math.max(0, retract)}px`);
        };
        new ResizeObserver(syncSticky).observe(header);
        syncSticky();
    }
    const menus = [...header.querySelectorAll('[data-nav-menu]')];
    const hoverSuppressed = new WeakSet();
    const closeMenus = except => menus.forEach(menu => { if (menu !== except) menu.open = false; });
    menus.forEach(menu => {
        menu.addEventListener('toggle', () => { if (menu.open) closeMenus(menu); });
        menu.addEventListener('pointerenter', event => {
            if (!hoverSuppressed.has(menu) && event.pointerType === 'mouse' && window.matchMedia('(min-width: 801px)').matches) {
                closeMenus(menu);
                menu.open = true;
            }
        });
        menu.addEventListener('pointerleave', event => {
            hoverSuppressed.delete(menu);
            if (event.pointerType === 'mouse' && !menu.contains(document.activeElement)) menu.open = false;
        });
    });
    document.addEventListener('click', event => { if (!header.contains(event.target)) closeMenus(); });
    document.addEventListener('keydown', event => {
        if (event.key !== 'Escape') return;
        const opened = menus.find(menu => menu.open);
        if (opened) hoverSuppressed.add(opened);
        closeMenus();
        opened?.querySelector('summary').focus();
    });
    header.addEventListener('focusout', event => {
        if (!header.contains(event.relatedTarget)) closeMenus();
    });
})();
