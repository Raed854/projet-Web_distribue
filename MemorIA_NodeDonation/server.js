const express = require('express');
const bodyParser = require('body-parser');
const cors = require('cors');
const os = require('os');
const { Sequelize, DataTypes } = require('sequelize');
const { Eureka } = require('eureka-js-client');

/**
 * MemorIA Donation Backend - Microservice Edition
 * - Node.js service registered as "MemorIA-donation" on the Eureka Server.
 * - Reachable through the Spring Cloud Gateway via lb://MemorIA-donation.
 * - Persistence via SQLite (zero-config H2 replacement).
 */

const app = express();

const PORT = parseInt(process.env.PORT, 10) || 8086;
const HOSTNAME = process.env.HOSTNAME || os.hostname() || 'localhost';
const EUREKA_HOST = process.env.EUREKA_HOST || 'localhost';
const EUREKA_PORT = parseInt(process.env.EUREKA_PORT, 10) || 8761;
const APP_NAME = 'MemorIA-donation';

// -------------------------------------------------------------------
// Middleware
// -------------------------------------------------------------------
app.use(cors({
  origin: ['http://localhost:4200', 'http://localhost:9090', 'http://localhost:3000'],
  credentials: true
}));
app.use(bodyParser.json());

// -------------------------------------------------------------------
// Database
// -------------------------------------------------------------------
const sequelize = new Sequelize({
  dialect: 'sqlite',
  storage: './h2_donation_emulation.db',
  logging: false
});

const Donation = sequelize.define('Donation', {
  amount:        { type: DataTypes.DOUBLE,  allowNull: false },
  currency:      { type: DataTypes.STRING,  defaultValue: 'USD' },
  dedicated:     { type: DataTypes.BOOLEAN, defaultValue: false },
  honoreeName:   { type: DataTypes.STRING,  allowNull: true },
  firstName:     { type: DataTypes.STRING,  allowNull: false },
  lastName:      { type: DataTypes.STRING,  allowNull: false },
  email:         { type: DataTypes.STRING,  allowNull: false, validate: { isEmail: true } },
  phone:         { type: DataTypes.STRING,  allowNull: true },
  receiveEmail:  { type: DataTypes.BOOLEAN, defaultValue: true }
});

sequelize.sync()
  .then(() => console.log('✅ Donation database synced (SQLite).'))
  .catch(err => console.error('❌ Sync error:', err));

// -------------------------------------------------------------------
// Health / Info endpoints (required by Eureka / Spring Cloud LB)
// -------------------------------------------------------------------
app.get('/actuator/health', (_req, res) => res.json({ status: 'UP' }));
app.get('/actuator/info', (_req, res) => res.json({ app: APP_NAME, port: PORT }));

// -------------------------------------------------------------------
// Business Routes
//   Exposed at /api/donations/** so the Gateway can route with a
//   simple Path=/api/donations/** predicate (no StripPrefix needed).
// -------------------------------------------------------------------
app.post('/api/donations', async (req, res) => {
  try {
    const donation = await Donation.create(req.body);
    res.status(201).json(donation);
  } catch (err) {
    res.status(400).json({ error: err.message });
  }
});

app.get('/api/donations', async (_req, res) => {
  try {
    const donations = await Donation.findAll({ order: [['createdAt', 'DESC']] });
    res.json(donations);
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

app.get('/api/donations/:id', async (req, res) => {
  try {
    const donation = await Donation.findByPk(req.params.id);
    if (!donation) return res.status(404).json({ error: 'Donation not found' });
    res.json(donation);
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// -------------------------------------------------------------------
// Eureka Client
// -------------------------------------------------------------------
const eurekaClient = new Eureka({
  instance: {
    app: APP_NAME,
    instanceId: `${HOSTNAME}:${APP_NAME}:${PORT}`,
    hostName: HOSTNAME,
    ipAddr: '127.0.0.1',
    port: { '$': PORT, '@enabled': true },
    vipAddress: APP_NAME,
    secureVipAddress: APP_NAME,
    statusPageUrl: `http://${HOSTNAME}:${PORT}/actuator/info`,
    healthCheckUrl: `http://${HOSTNAME}:${PORT}/actuator/health`,
    homePageUrl: `http://${HOSTNAME}:${PORT}/`,
    dataCenterInfo: {
      '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
      name: 'MyOwn'
    }
  },
  eureka: {
    host: EUREKA_HOST,
    port: EUREKA_PORT,
    servicePath: '/eureka/apps/',
    maxRetries: 10,
    requestRetryDelay: 2000
  }
});

eurekaClient.logger.level('warn');

// -------------------------------------------------------------------
// Startup
// -------------------------------------------------------------------
app.listen(PORT, () => {
  console.log(`🚀 Donation microservice running on http://${HOSTNAME}:${PORT}`);

  eurekaClient.start(err => {
    if (err) {
      console.error('❌ Eureka registration failed:', err.message);
    } else {
      console.log(`✅ Registered with Eureka as "${APP_NAME}" on ${EUREKA_HOST}:${EUREKA_PORT}`);
    }
  });
});

// Graceful shutdown — deregister from Eureka
const shutdown = () => {
  console.log('🛑 Shutting down - deregistering from Eureka...');
  eurekaClient.stop(() => process.exit(0));
  setTimeout(() => process.exit(0), 5000).unref();
};
process.on('SIGINT', shutdown);
process.on('SIGTERM', shutdown);
