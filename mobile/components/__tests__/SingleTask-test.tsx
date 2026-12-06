import { afterEach, beforeEach, expect, it, jest } from '@jest/globals';
import * as React from 'react';
import renderer, { act } from 'react-test-renderer';
import SingleTask from '../SingleTask';

jest.mock('../../hooks/useAuth', () => () => ({
  user: { id: 1 },
  hasCreatePermission: () => true,
  hasFeature: () => true
}));
jest.mock('react-i18next', () => ({
  useTranslation: () => ({ t: (key: string) => key })
}));
jest.mock('react-native-actions-sheet', () => ({
  SheetManager: { show: jest.fn() }
}));
jest.mock('react-native-paper', () => {
  const React = require('react');
  const { View, Text: RNText, TextInput: RNTextInput } = require('react-native');
  const TextInput = (props) => <RNTextInput {...props} />;
  TextInput.Icon = () => null;
  return {
    Button: ({ children }) => <View>{children}</View>,
    IconButton: () => null,
    Text: ({ children }) => <RNText>{children}</RNText>,
    TextInput,
    useTheme: () => ({ colors: { primary: '#000' } })
  };
});
jest.mock('../Themed', () => ({ View: require('react-native').View }));

const makeTask = (taskType: string, value?: string) =>
  ({
    id: 7,
    value,
    notes: null,
    images: [],
    taskBase: { id: 1, label: 'Task', taskType, options: [], user: null }
  }) as any;

const render = (task, handleChange) => {
  let tree: renderer.ReactTestRenderer;
  act(() => {
    tree = renderer.create(
      <SingleTask task={task} handleChange={handleChange} notes={new Map()} />
    );
  });
  return tree;
};

const type = (tree: renderer.ReactTestRenderer, text: string) => {
  const input = tree.root.findByProps({ label: 'value' });
  act(() => input.props.onChangeText(text));
};

beforeEach(() => jest.useFakeTimers());
afterEach(() => jest.useRealTimers());

it('saves a numeric value once, after typing stops', () => {
  const handleChange = jest.fn();
  const tree = render(makeTask('NUMBER'), handleChange);
  type(tree, '1');
  type(tree, '12');
  type(tree, '125');
  expect(handleChange).not.toHaveBeenCalled();
  act(() => jest.advanceTimersByTime(1000));
  expect(handleChange).toHaveBeenCalledTimes(1);
  expect(handleChange).toHaveBeenCalledWith('125', 7);
});

it('uses the latest handleChange instead of the first-render one', () => {
  const first = jest.fn();
  const latest = jest.fn();
  const task = makeTask('TEXT');
  const tree = render(task, first);
  act(() =>
    tree.update(
      <SingleTask task={task} handleChange={latest} notes={new Map()} />
    )
  );
  type(tree, 'OK');
  act(() => jest.advanceTimersByTime(1000));
  expect(first).not.toHaveBeenCalled();
  expect(latest).toHaveBeenCalledWith('OK', 7);
});

it('sends a pending value when the screen is left', () => {
  const handleChange = jest.fn();
  const tree = render(makeTask('TEXT'), handleChange);
  type(tree, 'OK');
  act(() => tree.unmount());
  expect(handleChange).toHaveBeenCalledWith('OK', 7);
});
