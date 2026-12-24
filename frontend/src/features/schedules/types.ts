export type ScheduleStatus = 'ACTIVE' | 'PAUSED' | 'COMPLETED'
export type ScheduleType = 'CRON' | 'ONE_TIME'
export type MisfirePolicy = 'SKIP' | 'FIRE_ONCE' | 'CATCH_UP_LIMITED'

export interface Schedule {
  id: string
  workflowDefinitionId: string
  name: string
  scheduleType: ScheduleType
  cronExpression?: string
  oneTimeAt?: string
  timezone: string
  misfirePolicy: MisfirePolicy
  status: ScheduleStatus
  nextFireAt?: string
  lastFiredAt?: string
}

export interface NewSchedule {
  name: string
  workflowDefinitionId: string
  scheduleType: ScheduleType
  cronExpression?: string
  oneTimeAt?: string
  timezone: string
  misfirePolicy: MisfirePolicy
}
