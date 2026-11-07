(() => {
    const container = document.getElementById('specFields');
    const fields = Array.from(container.querySelectorAll('.spec-field'));
    const search = document.getElementById('specSearch');
    const filledOnly = document.getElementById('filledOnly');
    const normalize = text => text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').toLowerCase();
    const groups = [
        {title: 'Thông số đã nhập', filled: true},
        {title: 'Bổ sung thông số khác', filled: false}
    ].map(group => {
        const details = document.createElement('details');
        details.open = group.filled || !fields.some(field => field.querySelector('input').value.trim());
        const summary = document.createElement('summary');
        const grid = document.createElement('div');
        grid.className = 'spec-group-grid';
        details.append(summary, grid);
        container.append(details);
        return {...group, details, summary, grid};
    });
    // Move existing controls; preserve names, values and datalist suggestions.
    fields.forEach(field => {
        const filled = Boolean(field.querySelector('input').value.trim());
        groups.find(group => group.filled === filled).grid.append(field);
    });
    document.querySelector('.spec-tools').hidden = false;
    function filter() {
        const query = normalize(search.value.trim());
        let count = 0;
        groups.forEach(group => {
            let visible = 0;
            group.grid.querySelectorAll('.spec-field').forEach(field => {
                const value = field.querySelector('input').value;
                const match = (!filledOnly.checked || Boolean(value.trim())) && normalize(field.querySelector('label').textContent + ' ' + value).includes(query);
                field.hidden = !match;
                if (match) visible++;
            });
            group.details.hidden = visible === 0;
            group.summary.textContent = group.title + ' (' + visible + ')';
            if (query || filledOnly.checked) group.details.open = true;
            count += visible;
        });
        document.getElementById('specCount').textContent = 'Hiển thị ' + count + '/' + fields.length + ' thông số';
        document.getElementById('specEmpty').hidden = count !== 0;
    }
    search.addEventListener('input', filter);
    filledOnly.addEventListener('change', filter);
    container.addEventListener('input', filter);
    filter();
})();
