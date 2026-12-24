export const FormError = ({ error }: { error: Error | null }) =>
  error && (
    <p role="alert" className="rounded-lg bg-flare/12 px-3 py-2.5 text-flare-soft">
      {error.message}
    </p>
  )
