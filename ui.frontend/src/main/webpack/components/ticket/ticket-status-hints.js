(function (window) {
    'use strict';

    var SUGGESTED_TARGETS = {
        Open: ['In Progress', 'Cancelled'],
        'In Progress': ['Resolved', 'Cancelled'],
        Resolved: ['Closed'],
        Closed: [],
        Cancelled: []
    };

    function getSuggestedStatusTargets(status) {
        return SUGGESTED_TARGETS[status] ? SUGGESTED_TARGETS[status].slice() : [];
    }

    window.MyticketsTicketStatusHints = {
        getSuggestedStatusTargets: getSuggestedStatusTargets
    };
}(window));
