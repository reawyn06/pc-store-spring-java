'use strict';
(() => {
    const form = document.getElementById('filterForm');
    const results = document.getElementById('productResults');
    const status = document.getElementById('filterStatus');
    const panel = document.getElementById('filterPanel');
    if (!form || !results) return;

    const pageUrl = form.getAttribute('action');
    const priceFields = '[name=minPrice],[name=maxPrice]';
    let timer;
    let requestId = 0;
    let pending;
    if (panel && window.matchMedia('(max-width: 800px)').matches) panel.open = false;

    function collectParams() {
        const params = new URLSearchParams();
        new FormData(form).forEach((value, key) => {
            if (String(value).trim()) params.append(key, value);
        });
        return params;
    }

    function markActivePreset() {
        const min = form.elements.minPrice.value;
        const max = form.elements.maxPrice.value;
        form.querySelectorAll('.price-presets button').forEach(button => {
            button.classList.toggle('active', Boolean(min || max) && (button.dataset.min || '') === min && (button.dataset.max || '') === max);
        });
    }

    function validPrices() {
        const min = form.elements.minPrice;
        const max = form.elements.maxPrice;
        max.setCustomValidity(min.value && max.value && Number(min.value) > Number(max.value)
            ? 'Giá đến phải lớn hơn hoặc bằng giá từ.' : '');
        return form.reportValidity();
    }

    async function load(params) {
        if (!validPrices()) return;
        const currentId = ++requestId;
        pending?.abort();
        pending = new AbortController();
        results.classList.add('is-loading');
        results.setAttribute('aria-busy', 'true');
        status.textContent = 'Đang cập nhật sản phẩm…';
        try {
            const response = await fetch(form.dataset.fragmentUrl + '?' + params.toString(), {
                headers: { 'X-Requested-With': 'fetch' }, signal: pending.signal
            });
            if (!response.ok) throw new Error('Không tải được danh sách sản phẩm.');
            const html = await response.text();
            if (currentId !== requestId) return;
            results.innerHTML = html;
            history.pushState(null, '', pageUrl + (params.size ? '?' + params.toString() : ''));
            const search = document.querySelector('.nav-search input[name=q]');
            if (search) search.value = params.get('q') || '';
            status.textContent = '';
            markActivePreset();
            // Handle images which failed before their event listener was available.
            results.querySelectorAll('[data-store-image]').forEach(image => {
                if (image.complete && !image.naturalWidth) image.hidden = true;
            });
        } catch (error) {
            if (error.name === 'AbortError' || currentId !== requestId) return;
            window.location.assign(pageUrl + '?' + params.toString());
        } finally {
            if (currentId === requestId) {
                results.classList.remove('is-loading');
                results.setAttribute('aria-busy', 'false');
            }
        }
    }

    document.addEventListener('change', event => {
        if (event.target.form === form && !event.target.matches(priceFields)) {
            clearTimeout(timer);
            load(collectParams());
        }
    });
    form.addEventListener('input', event => {
        if (!event.target.matches(priceFields)) return;
        clearTimeout(timer);
        timer = setTimeout(() => load(collectParams()), 500);
    });
    form.addEventListener('submit', event => {
        event.preventDefault();
        clearTimeout(timer);
        load(collectParams());
    });
    form.addEventListener('click', event => {
        const preset = event.target.closest('.price-presets button');
        if (!preset) return;
        clearTimeout(timer);
        form.elements.minPrice.value = preset.dataset.min || '';
        form.elements.maxPrice.value = preset.dataset.max || '';
        load(collectParams());
    });
    results.addEventListener('click', event => {
        const chip = event.target.closest('[data-clear-filter]');
        if (chip) {
            clearTimeout(timer);
            const key = chip.dataset.clearFilter;
            if (key === 'price') {
                form.elements.minPrice.value = '';
                form.elements.maxPrice.value = '';
            } else if (key === 'attr') {
                [...form.querySelectorAll('[name=attr]')].filter(input => input.value === chip.dataset.filterValue)
                    .forEach(input => { input.checked = false; });
            } else if (key === 'inStock') {
                form.elements.inStock.checked = false;
            } else if (key === 'q') {
                form.elements.q.value = '';
            }
            load(collectParams());
            return;
        }
        const page = event.target.closest('a.page-link');
        if (!page) return;
        event.preventDefault();
        clearTimeout(timer);
        load(new URL(page.href).searchParams);
        document.querySelector('.catalog-toolbar').scrollIntoView({
            behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth', block: 'start'
        });
    });
    window.addEventListener('popstate', () => window.location.reload());
    markActivePreset();
})();
