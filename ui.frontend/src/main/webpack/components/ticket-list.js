(function () {
    'use strict';

    var api = window.MyticketsTicketApi;
    var ui = window.MyticketsTicketUi;

    var hooks = {
        searchInput: '[data-cmp-hook-ticket-list="search-input"]',
        statusFilter: '[data-cmp-hook-ticket-list="status-filter"]',
        resultsBody: '[data-cmp-hook-ticket-list="results-body"]',
        loading: '[data-cmp-hook-ticket-list="loading"]',
        skeleton: '[data-cmp-hook-ticket-list="skeleton"]',
        error: '[data-cmp-hook-ticket-list="error"]',
        errorMessage: '[data-cmp-hook-ticket-list="error-message"]',
        empty: '[data-cmp-hook-ticket-list="empty"]',
        emptyTitle: '[data-cmp-hook-ticket-list="empty-title"]',
        emptyMessage: '[data-cmp-hook-ticket-list="empty-message"]',
        results: '[data-cmp-hook-ticket-list="results"]',
        resultSummary: '[data-cmp-hook-ticket-list="result-summary"]',
        retry: '[data-cmp-hook-ticket-list="retry"]'
    };

    function createCell(label, content) {
        var cell = document.createElement('td');
        cell.setAttribute('data-label', label);
        if (typeof content === 'string') {
            cell.innerHTML = content;
        } else {
            cell.appendChild(content);
        }
        return cell;
    }

    function renderRow(ticket, detailPage) {
        var row = document.createElement('tr');
        row.className = 'cmp-ticket-list__row';

        var titleCell = document.createElement('span');
        titleCell.className = 'cmp-ticket-list__ticket-title';
        titleCell.textContent = ticket.title;

        row.appendChild(createCell('ID',
            '<span class="cmp-ticket-list__ticket-id" title="' + ui.escapeHtml(ticket.id) + '">'
            + ui.escapeHtml(api.formatTicketId(ticket.id)) + '</span>'));
        row.appendChild(createCell('Title', titleCell));
        row.appendChild(createCell('Status',
            ui.createBadge(ticket.status, ui.statusBadgeModifier(ticket.status))));
        row.appendChild(createCell('Priority',
            ui.createBadge(ticket.priority, ui.priorityBadgeModifier(ticket.priority))));
        row.appendChild(createCell('Assignee',
            '<span class="cmp-ticket-list__assignee">' + ui.escapeHtml(ticket.assignedTo || 'Unassigned') + '</span>'));

        var created = document.createElement('span');
        created.className = 'cmp-ticket-list__date';
        created.textContent = api.formatDateShort(ticket.createdAt);
        row.appendChild(createCell('Created', created));

        var updated = document.createElement('span');
        updated.className = 'cmp-ticket-list__date';
        updated.textContent = api.formatDateShort(ticket.updatedAt);
        row.appendChild(createCell('Updated', updated));

        var actionCell = document.createElement('td');
        actionCell.setAttribute('data-label', 'Actions');

        if (detailPage) {
            var detailUrl = api.appendQueryParam(detailPage, 'ticketId', ticket.id);
            row.tabIndex = 0;
            row.setAttribute('role', 'link');
            row.setAttribute('aria-label', 'View ticket ' + ticket.title);

            var link = document.createElement('a');
            link.className = 'cmp-ticket-list__view-link';
            link.textContent = 'View details';
            link.href = detailUrl;
            actionCell.appendChild(link);

            row.addEventListener('click', function (event) {
                if (event.target.tagName === 'A') {
                    return;
                }
                window.location.href = detailUrl;
            });
            row.addEventListener('keydown', function (event) {
                if (event.key === 'Enter' || event.key === ' ') {
                    event.preventDefault();
                    window.location.href = detailUrl;
                }
            });
        }

        row.appendChild(actionCell);
        return row;
    }

    function updateResultSummary(summary, count, hasFilters) {
        if (!summary) {
            return;
        }
        if (!count) {
            summary.hidden = true;
            summary.textContent = '';
            return;
        }
        var label = count === 1 ? '1 ticket' : count + ' tickets';
        if (hasFilters) {
            label += ' matching your filters';
        }
        summary.textContent = 'Showing ' + label;
        summary.hidden = false;
    }

    function updateEmptyState(element, hasFilters, defaultMessage) {
        var emptyTitle = element.querySelector(hooks.emptyTitle);
        var emptyMessage = element.querySelector(hooks.emptyMessage);

        if (hasFilters) {
            if (emptyTitle) {
                emptyTitle.textContent = 'No matching tickets';
            }
            if (emptyMessage) {
                emptyMessage.textContent = 'Try adjusting your search or status filter.';
            }
        } else {
            if (emptyTitle) {
                emptyTitle.textContent = 'No tickets yet';
            }
            if (emptyMessage) {
                emptyMessage.textContent = defaultMessage || 'Create a ticket to get started.';
            }
        }
    }

    function initList(element) {
        var client = new api.TicketApiClient(api.readDataAttribute(element, 'data-api-base'));
        var detailPage = api.readDataAttribute(element, 'data-detail-page');
        var defaultEmptyMessage = api.readDataAttribute(element, 'data-empty-message');
        var searchInput = element.querySelector(hooks.searchInput);
        var statusFilter = element.querySelector(hooks.statusFilter);
        var resultsBody = element.querySelector(hooks.resultsBody);
        var loading = element.querySelector(hooks.loading);
        var skeleton = element.querySelector(hooks.skeleton);
        var error = element.querySelector(hooks.error);
        var errorMessage = element.querySelector(hooks.errorMessage);
        var empty = element.querySelector(hooks.empty);
        var results = element.querySelector(hooks.results);
        var resultSummary = element.querySelector(hooks.resultSummary);
        var retry = element.querySelector(hooks.retry);

        var loginPath = api.readDataAttribute(element, 'data-login-path');

        function loadTickets() {
            var query = searchInput && searchInput.value.trim() ? searchInput.value.trim() : '';
            var status = statusFilter && statusFilter.value ? statusFilter.value : '';
            var hasFilters = Boolean(query || status);

            ui.setVisible(loading, true);
            ui.setVisible(skeleton, true);
            ui.setVisible(error, false);
            ui.setVisible(empty, false);
            ui.setVisible(results, false);
            if (resultSummary) {
                resultSummary.hidden = true;
            }
            if (resultsBody) {
                resultsBody.innerHTML = '';
            }

            client.listTickets({
                q: query || undefined,
                status: status || undefined
            }).then(function (response) {
                if (!response.items.length) {
                    updateEmptyState(element, hasFilters, defaultEmptyMessage);
                    ui.setVisible(empty, true);
                    return;
                }

                response.items.forEach(function (ticket) {
                    resultsBody.appendChild(renderRow(ticket, detailPage));
                });
                updateResultSummary(resultSummary, response.items.length, hasFilters);
                ui.setVisible(results, true);
            }).catch(function (e) {
                if (api.handleAuthApiError(e, loginPath)) {
                    return;
                }
                if (errorMessage) {
                    errorMessage.textContent = ui.formatApiError(e, 'Failed to load tickets.');
                }
                ui.setVisible(error, true);
            }).finally(function () {
                ui.setVisible(loading, false);
                ui.setVisible(skeleton, false);
            });
        }

        var debouncedLoad = api.debounce(loadTickets, 300);
        if (searchInput) {
            searchInput.addEventListener('input', debouncedLoad);
        }
        if (statusFilter) {
            statusFilter.addEventListener('change', loadTickets);
        }
        if (retry) {
            retry.addEventListener('click', loadTickets);
        }
        loadTickets();
    }

    api.initComponent('[data-cmp-is="ticket-list"]', initList);
}());
