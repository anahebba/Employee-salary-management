import axios from 'axios';

const api = axios.create({ baseURL: 'http://localhost:8081/api/insights' });

export const explainCountryPay = async (country) =>
  (await api.post('/country-pay', null, { params: { country } })).data;

export const understandSearch = async (sentence) =>
  (await api.post('/employee-search', { sentence })).data;