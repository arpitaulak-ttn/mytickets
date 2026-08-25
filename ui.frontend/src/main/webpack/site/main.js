
// Stylesheets
import './main.scss';

// Shared ticket utilities must load before component scripts.
import '../components/ticket/ticket-api.js';
import '../components/ticket/ticket-ui.js';
import '../components/ticket/ticket-status-hints.js';

// Component scripts
import '../components/ticket-list.js';
import '../components/ticket-form.js';
import '../components/ticket-detail.js';
import '../components/_helloworld.js';
