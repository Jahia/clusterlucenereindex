// Test doubles for the @jahia/moonstone components of the page, with the markup of the real ones that the tests need.
import {useEffect, useRef} from 'react';

export const Button = ({label, onClick, isDisabled, size, variant, ...rest}) => (
    <button type="button" disabled={isDisabled} data-size={size} data-variant={variant} onClick={onClick} {...rest}>{label}</button>
);

export const Loader = () => <span data-testid="loader"/>;
export const Search = () => <svg data-testid="icon-search"/>;
export const Paper = ({children, ...rest}) => <section {...rest}>{children}</section>;

export const Typography = ({children, component: Component = 'p', variant, weight, ...rest}) => (
    <Component data-variant={variant} {...rest}>{children}</Component>
);

export const LayoutContent = ({header, children, hasPadding, ...rest}) => <div {...rest}>{header}{children}</div>;
export const Header = ({title, mainActions}) => <header><h1>{title}</h1>{mainActions}</header>;

export const Table = ({children, ...rest}) => <table {...rest}>{children}</table>;
export const TableHead = ({children}) => <thead>{children}</thead>;
export const TableBody = ({children}) => <tbody>{children}</tbody>;
export const TableRow = ({children}) => <tr>{children}</tr>;
export const TableHeadCell = ({children, width, ...rest}) => <th {...rest}>{children}</th>;
export const TableBodyCell = ({children, width, ...rest}) => <td {...rest}>{children}</td>;

export const Modal = ({isOpen, onOpenChange, size, children, ...rest}) => {
    const dialog = useRef(null);
    useEffect(() => {
        if (isOpen) {
            dialog.current.querySelector('button').focus();
        }
    }, [isOpen]);
    return isOpen && (
        <div ref={dialog} role="dialog" aria-modal="true" onKeyDown={e => e.key === 'Escape' && onOpenChange(false)} {...rest}>{children}</div>
    );
};

export const ModalHeader = ({title, ...rest}) => <header {...rest}>{title}</header>;
export const ModalBody = ({children}) => <div>{children}</div>;
export const ModalFooter = ({children, ...rest}) => <footer {...rest}>{children}</footer>;
