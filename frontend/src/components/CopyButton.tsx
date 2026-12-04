import { Check, Copy } from 'lucide-react';
import { Button, type ButtonProps } from './ui';
import { useCopy } from '../hooks/useCopy';

export function CopyButton({ text, label = 'Copy', iconOnly = false, ...props }: { text: string; label?: string; iconOnly?: boolean } & Omit<ButtonProps, 'onClick'>) {
  const { copied, copy } = useCopy();
  return (
    <Button
      variant="secondary"
      size={iconOnly ? 'icon' : 'md'}
      onClick={() => copy(text)}
      aria-label={iconOnly ? `Copy ${text}` : undefined}
      title={iconOnly ? 'Copy short link' : undefined}
      {...props}
    >
      {copied ? <Check className="h-4 w-4 text-emerald-600 dark:text-emerald-400" aria-hidden /> : <Copy className="h-4 w-4" aria-hidden />}
      {!iconOnly && <span>{copied ? 'Copied' : label}</span>}
    </Button>
  );
}
