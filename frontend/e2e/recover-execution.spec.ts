import { expect, type Page, test } from '@playwright/test'
import { connectWorker } from './worker'

const QUEUE = 'e2e'

const definition = JSON.stringify({
  tasks: ['charge-card', 'book-courier'].map((taskKey, index, keys) => ({
    taskKey,
    taskType: 'demo',
    queue: QUEUE,
    dependsOn: keys.slice(0, index),
    retryPolicy: {
      maxAttempts: 1,
      initialDelaySeconds: 1,
      multiplier: 1,
      maximumDelaySeconds: 1,
      jitterFactor: 0,
    },
  })),
})

async function createAccount(page: Page) {
  await page.goto('/')
  await page.getByRole('link', { name: 'Create an account' }).click()
  await page.getByLabel('Your name').fill('Test')
  await page.getByLabel('Email').fill(`${crypto.randomUUID()}@example.com`)
  await page.getByLabel('Password').fill('a-long-password')
  await page.getByLabel('Team name').fill('Test team')
  await page.getByRole('button', { name: 'Create account' }).click()
  await expect(page.getByText('Test team')).toBeVisible()
}

async function addWorker(page: Page) {
  await page.getByRole('link', { name: 'Workers' }).click()
  await page.getByRole('button', { name: 'Add worker' }).click()
  const dialog = page.getByRole('dialog')
  await dialog.getByLabel('Name').fill('worker-1')
  await dialog.getByLabel('Queues').fill(QUEUE)
  await dialog.getByRole('button', { name: 'Add worker' }).click()
  const key = await dialog.getByText(/^ork_/).innerText()
  await dialog.getByRole('button', { name: 'Done' }).click()
  return key
}

async function startWorkflow(page: Page) {
  await page.getByRole('link', { name: 'Workflows' }).click()
  await page.getByRole('button', { name: 'New workflow' }).click()
  await page.getByRole('dialog').getByLabel('Name').fill('Delivery')
  await page.getByRole('button', { name: 'Create workflow' }).click()
  await page.getByLabel('Definition').fill(definition)
  await page.getByRole('button', { name: 'Publish' }).click()
  await page.getByRole('button', { name: 'Start execution' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Start execution' }).click()
  await expect(page).toHaveURL(/\/executions\/.+/)
}

test('a failed task is retried and the execution succeeds', async ({ page, request }) => {
  await createAccount(page)
  const worker = connectWorker(request, await addWorker(page), QUEUE)
  await startWorkflow(page)

  await worker.complete('charge-card')
  await worker.fail('book-courier', 'Courier API timed out')
  await expect(page.getByText('Courier API timed out')).toBeVisible()

  await page.getByRole('link', { name: 'Dead letter' }).click()
  await expect(page.getByRole('heading', { name: 'Dead letter' })).toBeVisible()
  await page.getByRole('link', { name: 'book-courier' }).click()

  await page.getByRole('button', { name: 'Retry now' }).click()
  await worker.complete('book-courier')
  await expect(page.getByRole('main').getByText('Succeeded', { exact: true })).toBeVisible()
})
