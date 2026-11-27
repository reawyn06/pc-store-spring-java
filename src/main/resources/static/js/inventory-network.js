const parallelForm = document.querySelector('#parallel-lookup');

parallelForm.addEventListener('submit', async event => {
    event.preventDefault();
    const skus = document.querySelector('#parallel-skus').value.split(/\r?\n/)
        .map(value => value.trim()).filter(Boolean);
    const status = document.querySelector('#parallel-status');
    if (skus.length < 2 || skus.length > 8 || skus.some(sku => sku.length > 50)) {
        status.textContent = 'Nhập 2–8 mã SKU, tối đa 50 ký tự mỗi mã.';
        return;
    }
    const button = parallelForm.querySelector('button');
    const table = document.querySelector('#parallel-table');
    const rows = document.querySelector('#parallel-results');
    button.disabled = true;
    table.hidden = true;
    status.textContent = 'Đang gửi ' + skus.length + ' yêu cầu song song…';
    try {
        const probes = await Promise.all(skus.map(async sku => {
            const url = new URL(parallelForm.action);
            url.searchParams.set('sku', sku);
            try {
                const response = await fetch(url, {headers: {Accept: 'application/json'}, cache: 'no-store'});
                if (!response.ok) throw new Error('HTTP request failed');
                return await response.json();
            } catch {
                return {sku, error: 'Không truy cập được kết quả.'};
            }
        }));
        rows.replaceChildren();
        for (const probe of probes) {
            const row = rows.insertRow();
            const result = probe.result;
            const details = result ? result.name + ' · Còn ' + result.quantity + ' · '
                + Number(result.price).toLocaleString('vi-VN') + ' ₫' : probe.error;
            for (const value of [probe.sku, details, probe.worker || '—',
                probe.worker ? probe.milliseconds + ' ms' : '—']) {
                row.insertCell().textContent = value;
            }
        }
        table.hidden = false;
        status.textContent = 'Đã nhận kết quả cho ' + probes.length + ' yêu cầu.';
    } finally {
        button.disabled = false;
    }
});
