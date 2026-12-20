const speciesNames = { CAT: 'Кошка', DOG: 'Собака', RABBIT: 'Кролик', OTHER: 'Другое' };
const statusNames = {
    IN_SHELTER: 'В приюте', ADOPTED: 'Усыновлено', TREATMENT: 'На лечении',
    PENDING: 'На рассмотрении', APPROVED: 'Одобрена', REJECTED: 'Отклонена'
};

async function api(url, method = 'GET', data) {
    const options = { method };
    if (data !== undefined) {
        options.headers = { 'Content-Type': 'application/json' };
        options.body = JSON.stringify(data);
    }
    const response = await fetch('/api' + url, options);
    if (!response.ok) {
        const error = await response.json().catch(() => ({}));
        throw new Error(error.message || 'Ошибка HTTP ' + response.status);
    }
    return response.status === 204 ? null : response.json();
}

function showMessage(text, isError = false) {
    const message = document.getElementById('message');
    message.textContent = text;
    message.classList.toggle('error', isError);
    message.hidden = false;
}

function addRow(table, values) {
    const row = table.insertRow();
    for (const value of values) {
        row.insertCell().textContent = value ?? '';
    }
    return row;
}

function addStatus(row, status) {
    const cell = row.insertCell();
    cell.textContent = statusNames[status] || status;
    cell.className = 'status ' + status;
}

function addButton(cell, title, action, className = '') {
    const button = document.createElement('button');
    button.type = 'button';
    button.textContent = title;
    button.className = className;
    button.addEventListener('click', action);
    cell.append(button);
}

function showEmpty(table, columns) {
    if (table.rows.length === 0) {
        const cell = table.insertRow().insertCell();
        cell.colSpan = columns;
        cell.textContent = 'Пока нет записей';
    }
}

function fillSelect(id, items, label) {
    const select = document.getElementById(id);
    const previous = select.value;
    select.replaceChildren(new Option('Выберите...', ''));
    for (const item of items) {
        select.add(new Option(label(item), item.id));
    }
    if (items.some(item => String(item.id) === previous)) {
        select.value = previous;
    }
}

async function loadData() {
    const [animals, adopters, requests] = await Promise.all([
        api('/animals'), api('/adopters'), api('/requests')
    ]);
    const animalTable = document.getElementById('animal-list');
    const adopterTable = document.getElementById('adopter-list');
    const requestTable = document.getElementById('request-list');
    document.getElementById("animal-details").hidden = true;
    animalTable.replaceChildren();
    adopterTable.replaceChildren();
    requestTable.replaceChildren();

    for (const animal of animals) {
        const row = addRow(animalTable, [
            animal.id, animal.name, speciesNames[animal.species], animal.breed, animal.age
        ]);
        addStatus(row, animal.status);
        const actions = row.insertCell();
        addButton(actions, 'Подробнее', async () => {
            try {
                const a = await api('/animals/' + animal.id);
                const details = document.getElementById('animal-details');
                details.textContent = a.name + ' · поступление: ' + a.arrivalDate +
                    ' · статус: ' + statusNames[a.status];
                details.hidden = false;
            } catch (error) {
                showMessage(error.message, true);
            }
        }, 'secondary');
        addButton(actions, 'Удалить', () => {
            if (confirm('Удалить животное ' + animal.name + '?')) {
                change(() => api('/animals/' + animal.id, 'DELETE'), 'Животное удалено');
            }
        }, 'danger');
    }

    for (const adopter of adopters) {
        addRow(adopterTable, [adopter.id, adopter.fullName, adopter.phone, adopter.mail]);
    }

    for (const request of requests) {
        const animal = animals.find(a => a.id === request.animalId);
        const adopter = adopters.find(a => a.id === request.adopterId);
        const row = addRow(requestTable, [
            request.id, animal ? animal.name : request.animalId,
            adopter ? adopter.fullName : request.adopterId, request.creatData
        ]);
        addStatus(row, request.status);
        const actions = row.insertCell();
        if (request.status === 'PENDING') {
            addButton(actions, 'Одобрить', () =>
                change(() => api('/requests/' + request.id + '/approve', 'POST'), 'Заявка одобрена')
            );
        }
    }

    showEmpty(animalTable, 7);
    showEmpty(adopterTable, 4);
    showEmpty(requestTable, 6);
    fillSelect('animal-select', animals.filter(a => a.status === 'IN_SHELTER'),
        a => a.name + ' (ID ' + a.id + ')');
    fillSelect('adopter-select', adopters, a => a.fullName + ' (ID ' + a.id + ')');
    document.getElementById('request-form').querySelector('button').disabled =
        !animals.some(a => a.status === 'IN_SHELTER') || adopters.length === 0;
}

async function change(action, successMessage) {
    try {
        await action();
        showMessage(successMessage);
        await loadData();
    } catch (error) {
        showMessage(error.message, true);
    }
}

function connectForm(id, url, convert, message) {
    const form = document.getElementById(id);
    form.addEventListener('submit', event => {
        event.preventDefault();
        const data = Object.fromEntries(new FormData(form));
        convert(data);
        change(async () => {
            await api(url, 'POST', data);
            form.reset();
        }, message);
    });
}

connectForm('animal-form', '/animals', data => { data.age = Number(data.age); }, 'Животное добавлено');
connectForm('adopter-form', '/adopters', () => {}, 'Усыновитель добавлен');
connectForm('request-form', '/requests', data => {
    data.animalId = Number(data.animalId);
    data.adopterId = Number(data.adopterId);
}, 'Заявка создана');

loadData().catch(error => showMessage(error.message, true));
