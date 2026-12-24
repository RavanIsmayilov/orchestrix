const SOURCE_URL = 'https://github.com/RavanIsmayilov/orchestrix'

export const DemoNote = () => (
  <p className="border-b border-smoke bg-surface px-4 py-2 text-center text-sm text-ash">
    This demo runs in your browser with sample data, without the real backend.{' '}
    <a href={SOURCE_URL} className="whitespace-nowrap text-white underline underline-offset-4">
      See the code
    </a>
  </p>
)
