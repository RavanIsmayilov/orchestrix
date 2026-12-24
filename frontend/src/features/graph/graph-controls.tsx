import { type FitViewOptions, Panel, useReactFlow } from '@xyflow/react'
import { Maximize, Minus, Plus } from 'lucide-react'

export const fitViewOptions: FitViewOptions = { padding: '32px', maxZoom: 1 }

const buttonClass = 'grid size-9 place-items-center text-ash hover:bg-shell hover:text-white'

export function GraphControls() {
  const { zoomIn, zoomOut, fitView } = useReactFlow()
  return (
    <Panel
      position="bottom-left"
      className="flex overflow-hidden rounded-lg border border-smoke bg-surface"
    >
      <button type="button" aria-label="Zoom out" className={buttonClass} onClick={() => zoomOut()}>
        <Minus className="size-4" />
      </button>
      <button type="button" aria-label="Zoom in" className={buttonClass} onClick={() => zoomIn()}>
        <Plus className="size-4" />
      </button>
      <button
        type="button"
        aria-label="Show the whole workflow"
        className={buttonClass}
        onClick={() => fitView({ ...fitViewOptions, duration: 300 })}
      >
        <Maximize className="size-4" />
      </button>
    </Panel>
  )
}
