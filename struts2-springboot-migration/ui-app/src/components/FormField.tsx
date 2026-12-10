import { TextField, type TextFieldProps } from '@mui/material'

export type FormFieldProps = Omit<TextFieldProps, 'error'> & {
  /** Validation message (for example from a Zod schema via react-hook-form). Empty means no error. */
  error?: string
}

/**
 * Text input for react-hook-form. Pass the register() ref as inputRef, not ref,
 * so focus and validation go to the <input>:
 *   const { ref, ...field } = register('name')
 *   <FormField inputRef={ref} {...field} error={errors.name?.message} />
 */
export function FormField({ error, helperText, ...props }: FormFieldProps) {
  return (
    <TextField
      fullWidth
      {...props}
      error={Boolean(error)}
      helperText={error ?? helperText}
    />
  )
}
